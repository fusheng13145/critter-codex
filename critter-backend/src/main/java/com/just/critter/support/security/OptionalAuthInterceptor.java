package com.just.critter.support.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 可选鉴权拦截器：用于 03 文档标注为"公开"的接口族
 * （/animals、/groups、/species、/occurrences、/points、/projects、/plans、/comments）。
 *
 * <p>行为：带了合法 Bearer 令牌就解析并写入 {@link AuthContext}，服务层据此做字段裁剪与审计；
 * 公开只读接口（无 {@link RequireRoles} 注解）没带令牌、令牌过期或非法时一律放行，不抛 20001。
 * 族内混有的写/审核接口（带 {@link RequireRoles} 注解）仍强制校验：未登录抛 20001，
 * 角色不符抛 40301，避免整族被可选鉴权放过角色闸门。</p>
 *
 * <p>与 {@link AuthInterceptor} 分开成两个 Bean 的意义：拦截器注册表按路径区分，
 * 不靠"白名单"把接口整段变成匿名——匿名白名单里的请求永远不会解析令牌。</p>
 */
public class OptionalAuthInterceptor implements HandlerInterceptor {

    private final AuthInterceptor delegate;

    public OptionalAuthInterceptor(AuthInterceptor delegate) {
        this.delegate = delegate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        try {
            delegate.authenticateIfPresent(request);
            delegate.enforceRoles(handler);
        } catch (RuntimeException ex) {
            // 角色校验失败会抛出 20003，此时 afterCompletion 不保证执行，必须立即清上下文。
            AuthContext.clear();
            throw ex;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 线程复用，必须清掉，否则下一个请求会串到上一个用户
        AuthContext.clear();
    }
}
