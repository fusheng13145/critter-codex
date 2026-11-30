import catOrangeWhite from '@/assets/species/cat.jpg'
import catBlack from '@/assets/species/cat-black.jpg'
import catWhite from '@/assets/species/cat-white.jpg'
import catTabby from '@/assets/species/cat-tabby.jpg'
import catYellow from '@/assets/species/cat-yellow.jpg'
import catCalico from '@/assets/species/cat-calico.jpg'
import dogYellow from '@/assets/species/dog.jpg'
import dogTabby from '@/assets/species/dog-tabby.jpg'
import dogBlack from '@/assets/species/dog-black.jpg'
import dogWhite from '@/assets/species/dog-white.jpg'
import otherHedgehog from '@/assets/species/other.jpg'
import otherBird from '@/assets/species/bird.jpg'

/**
 * 档案默认封面：档案没有绑定上传照片时，按物种与毛色给一张统一风格的默认图。
 * 一旦档案绑定了 coverFileId，页面优先展示上传照片。
 */
const CAT_BY_COLOR: Record<string, string> = {
  ORANGE_WHITE: catOrangeWhite,
  BLACK: catBlack,
  WHITE: catWhite,
  TABBY: catTabby,
  YELLOW: catYellow,
  CALICO: catCalico,
}

const DOG_BY_COLOR: Record<string, string> = {
  YELLOW: dogYellow,
  TABBY: dogTabby,
  BLACK: dogBlack,
  WHITE: dogWhite,
}

function pickByCode(code: string): number {
  let sum = 0
  for (const char of code) sum += char.charCodeAt(0)
  return sum
}

export function defaultCover(category?: string | null, color?: string | null, code = ''): string {
  if (category === 'CAT') return CAT_BY_COLOR[color ?? ''] ?? catOrangeWhite
  if (category === 'DOG') return DOG_BY_COLOR[color ?? ''] ?? dogYellow
  return pickByCode(code) % 2 === 0 ? otherHedgehog : otherBird
}
