import type {
  CmsArticle,
  CmsFactory,
  HomeData,
  InquiryPayload,
  PageResult,
  PortalNav,
  PortalSite,
  ProductCard,
  ProductDetail,
  SizeGuideData
} from './types'

interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
}

const BASE = (import.meta.env.VITE_API_BASE as string | undefined) || ''

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${path}`, {
    ...init,
    headers: {
      Accept: 'application/json',
      ...(init?.body ? { 'Content-Type': 'application/json' } : {}),
      ...(init?.headers || {})
    }
  })
  if (!res.ok) {
    throw new Error(`HTTP ${res.status}`)
  }
  const body = (await res.json()) as ApiEnvelope<T>
  if (body.code !== 0) {
    throw new Error(body.message || 'Request failed')
  }
  return body.data
}

function query(params: Record<string, string | number | undefined | null>) {
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && String(value) !== '') {
      search.set(key, String(value))
    }
  })
  const qs = search.toString()
  return qs ? `?${qs}` : ''
}

export interface ProductQuery {
  page?: number
  size?: number
  categoryId?: number | string
  keyword?: string
  material?: string
  scene?: string
}

export interface ArticleQuery {
  page?: number
  size?: number
  articleType?: string
}

export const api = {
  nav: () => request<PortalNav[]>('/api/v1/portal/nav'),
  site: () => request<PortalSite>('/api/v1/portal/site'),
  home: () => request<HomeData>('/api/v1/portal/home'),
  products: (params: ProductQuery = {}) =>
    request<PageResult<ProductCard>>(`/api/v1/portal/products${query({ ...params })}`),
  product: (id: number | string) => request<ProductDetail>(`/api/v1/portal/product/${id}`),
  factory: () => request<CmsFactory>('/api/v1/portal/factory'),
  articles: (params: ArticleQuery = {}) =>
    request<PageResult<CmsArticle>>(`/api/v1/portal/articles${query({ ...params })}`),
  article: (id: number | string) => request<CmsArticle>(`/api/v1/portal/article/${id}`),
  sizeGuide: () => request<SizeGuideData>('/api/v1/portal/size-guide'),
  inquiry: (payload: InquiryPayload) =>
    request<unknown>('/api/v1/portal/inquiry', {
      method: 'POST',
      body: JSON.stringify(payload)
    })
}
