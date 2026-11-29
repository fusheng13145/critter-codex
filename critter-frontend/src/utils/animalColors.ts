import { fetchDicts } from '@/api/dict'
import type { DictItem } from '@/api/types'
import type { SelectOption } from '@/utils/domain'

/**
 * 毛色字典的前端缓存与分组口径。
 * 数据源为后台字典 ANIMAL_COLOR：category 为 NULL 表示通用、各类别共用，
 * 否则仅在对应动物类别（CAT/DOG/OTHER）下出现。
 */

let items: DictItem[] | null = null
const labelMap = new Map<string, string>()

/** 首次使用前拉取毛色字典；已加载则直接复用。 */
export async function ensureAnimalColors(): Promise<void> {
  if (items) return
  const bundle = await fetchDicts(['ANIMAL_COLOR'])
  items = bundle.dicts.ANIMAL_COLOR ?? []
  labelMap.clear()
  items.forEach((item) => labelMap.set(item.key, item.label))
}

/** 后台改动字典后清缓存重拉。 */
export function refreshAnimalColors(): Promise<void> {
  items = null
  labelMap.clear()
  return ensureAnimalColors()
}

function matches(category: string | null | undefined, item: DictItem): boolean {
  return !item.category || item.category === category
}

/** 取某一类别下的可选毛色：通用项 + 该类别特有项，保持字典排序。 */
export function colorOptionsByCategory(category: string | null | undefined): SelectOption[] {
  const list = items ?? []
  return list
    .filter((item) => matches(category, item))
    .map((item) => ({ value: item.key, label: item.label }))
}

/** 毛色 key → 中文展示名；字典未命中时回退原值，避免老档案显示空白。 */
export function colorLabel(code: string | null | undefined): string {
  if (!code) return ''
  return labelMap.get(code) ?? code
}
