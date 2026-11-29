/**
 * 业务域二级导航的唯一来源。
 *
 * 同一域内的列表、详情、审核页统一引用同一份数组：
 * 增删入口只改这里，避免出现“项目页有资金台账、台账页没有捐赠核对”这类漂移。
 * adminOnly 由 SectionTabs 按当前角色过滤，不在页面里各写一遍 v-if。
 */
export interface NavTab {
  label: string
  path: string
  adminOnly?: boolean
  /** 详情页仍高亮所属列表入口，如 /animals/CAT-2026-104 高亮 /animals */
  matchPrefix?: boolean
}

/** 档案域：个体、群体、物种、点位、巡查、素材审核。 */
export const ARCHIVE_TABS: NavTab[] = [
  { label: '个体档案', path: '/animals', matchPrefix: true },
  { label: '群体档案', path: '/groups' },
  { label: '物种名录', path: '/species' },
  { label: '点位维护', path: '/points', adminOnly: true },
  { label: '巡查记录', path: '/patrols', adminOnly: true },
  { label: '素材审核', path: '/media', adminOnly: true },
]

/** 资金域：项目、捐赠核对、台账、支出复核。台账与支出仅管理员可读。 */
export const FUND_TABS: NavTab[] = [
  { label: '募捐项目', path: '/projects', matchPrefix: true },
  { label: '捐赠核对', path: '/donations', adminOnly: true },
  { label: '资金台账', path: '/ledger', adminOnly: true },
  { label: '支出复核', path: '/expenses', adminOnly: true },
]

/** 救助域：上报、我的上报、工单看板。 */
export const RESCUE_TABS: NavTab[] = [
  { label: '我要上报', path: '/report' },
  { label: '我的上报', path: '/report/mine' },
  { label: '工单看板', path: '/orders', adminOnly: true },
]

/** 认养域：专区、离校领养、方案配置。 */
export const ADOPT_TABS: NavTab[] = [
  { label: '认养专区', path: '/adopt', matchPrefix: true },
  { label: '离校领养', path: '/adoption-requests' },
  { label: '方案配置', path: '/adopt/plans', adminOnly: true },
]

/** 医疗域：医疗协作、TNR 全链路。 */
export const MEDICAL_TABS: NavTab[] = [
  { label: '医疗协作', path: '/medical' },
  { label: 'TNR 全链路', path: '/tnr' },
]
