export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

export interface PortalNav {
  id: number
  name: string
  nameEn: string
  path: string
  sort?: number
}

export interface PortalSite {
  siteName: string
  logo: string
  icp: string
  seoTitle: string
  seoKeywords: string
  seoDescription: string
  servicePhone: string
  serviceHours: string
  wholesaleMoq: string
}

export interface PortalCategory {
  id: number
  parentId: number
  name: string
  nameEn: string
  children?: PortalCategory[]
}

export interface ColorSwatch {
  id?: number
  name: string
  rgb: string
}

export interface ProductCard {
  id: number
  spuNo: string
  name: string
  nameEn: string
  priceLow: number
  craft: string
  material: string
  needleCount?: string
  image: string | null
  colors?: ColorSwatch[]
}

export interface PdColor {
  id: number
  colorCode: string
  colorName: string
  colorNameEn?: string
  rgb: string
}

export interface PdSize {
  id: number
  sizeCode: string
  sizeName: string
  sizeType: 'ADULT' | 'BABY' | 'CHILD' | string
  footMin?: number
  footMax?: number
  shoeMin?: number
  shoeMax?: number
  ageMinMonth?: number
  ageMaxMonth?: number
}

export interface PdSku {
  id: number
  skuCode: string
  colorId: number
  colorName: string
  colorRgb: string | null
  sizeId: number
  sizeName: string
  retailPrice: number
  memberPrice: number
  imageUrl: string | null
  available: number
}

export interface PdSpuImage {
  id: number
  colorId?: number | null
  imageType: string
  url: string
  sort: number
}

export interface PdFiber {
  id: number
  fiberName: string
  percent: number
}

export interface PdWholesalePrice {
  id: number
  minQty: number
  maxQty: number | null
  price: number
}

export interface PdReview {
  id: number
  rating: number
  content: string
  images?: string
  reply?: string
  createdAt?: string
}

export interface ProductDetail {
  id: number
  spuNo: string
  name: string
  nameEn: string
  description: string
  descriptionEn: string
  needleCount: string
  craft: string
  material: string
  thickness: string
  season: string
  scene: string
  origin: string
  brand: string
  spec: string
  safetyCategory: string
  execStandard: string
  qualityGrade: string
  careMethod: string
  manufacturer: string
  manufacturerAddr: string
  certReportNo?: string
  certOrg?: string
  colorDiffNotice: string
  fibers: PdFiber[]
  images: PdSpuImage[]
  skus: PdSku[]
  colors: PdColor[]
  sizes: PdSize[]
  wholesalePrices: PdWholesalePrice[]
  reviews: PdReview[]
  sizeGuide: PdSize[]
}

export interface CmsFactory {
  id: number
  name: string
  areaSqm: number
  machineCount: number
  needleTypes: string
  monthlyCapacity: string
  finishing: string
  qcProcess: string
  certifications: string
  cases: string
  videoUrl: string
  intro: string
  introEn: string
}

export interface CmsBanner {
  id: number
  name: string
  imageUrl: string
  linkUrl: string
  sort: number
  status: string
}

export interface CmsArticle {
  id: number
  articleType: string
  title: string
  titleEn: string
  summary: string
  summaryEn: string
  content: string
  contentEn: string
  cover: string
  author: string
  status: string
  publishAt: string
  seoTitle?: string
  seoKeywords?: string
  seoDescription?: string
}

export interface CmsAsset {
  id: number
  assetType: string
  title: string
  url: string
  coverUrl?: string
  sort: number
  status: string
}

export interface HomeData {
  site: PortalSite
  factory: CmsFactory
  banners: CmsBanner[]
  categories: PortalCategory[]
  products: ProductCard[]
  articles: CmsArticle[]
  assets: CmsAsset[]
}

export interface SizeGuideData {
  sizes: PdSize[]
  tips: string[]
}

export interface InquiryPayload {
  type: 'OEM' | 'WHOLESALE'
  contactName: string
  phone: string
  company?: string
  email?: string
  requirement?: string
  source: 'PORTAL'
}
