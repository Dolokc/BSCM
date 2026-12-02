<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import heroLogo from './assets/hero.png'
import { request } from './api'
import { loadAmap } from './amapLoader'
import ShopMap from './components/ShopMap.vue'

const amapJsApiKey = import.meta.env.VITE_AMAP_JS_API_KEY || ''
const amapSecurityJsCode = import.meta.env.VITE_AMAP_SECURITY_JS_CODE || ''

const fallbackShopImages = [
  'https://images.unsplash.com/photo-1552566626-52f8b828add9?auto=format&fit=crop&w=900&q=85',
  'https://images.unsplash.com/photo-1501339847302-ac426a4a7cbb?auto=format&fit=crop&w=900&q=85',
  'https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?auto=format&fit=crop&w=900&q=85',
  'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=900&q=85',
  'https://images.unsplash.com/photo-1515003197210-e0cd71810b5f?auto=format&fit=crop&w=900&q=85',
]
const heroImage =
  'https://images.unsplash.com/photo-1515003197210-e0cd71810b5f?auto=format&fit=crop&w=1800&q=90'

const activeTab = ref('recommend')
const viewMode = ref('food')
const search = ref('')
const shops = ref([])
const drinkShops = ref([])
const favoriteShops = ref([])
const notes = ref([])
const selectedShop = ref(null)
const selectedNote = ref(null)
const selectedItem = ref(null)
const itemNotes = ref([])
const comments = ref([])
const location = ref(null)
const locationError = ref('')
const nearbyError = ref('')
const loadingShops = ref(false)
const loadingDrinks = ref(false)
const loadingNotes = ref(false)
const loadingMenu = ref(false)
const loadingComments = ref(false)
const toast = ref('')
const toastTimer = ref(null)

const authOpen = ref(false)
const authMode = ref('login')
const authLoading = ref(false)
const authForm = ref({
  identifier: '',
  nickname: '',
  account: '',
  phone: '',
  password: '',
  confirmPassword: '',
})
const authUser = ref(readStoredUser())

const aiOpen = ref(false)
const aiSessionLoading = ref(false)
const aiLoading = ref(false)
const aiQuestion = ref('')
const aiConversationId = ref(null)
const aiMessages = ref([])
const aiModel = ref('')

const composerOpen = ref(false)
const composerLoading = ref(false)
const fileInput = ref(null)
const noteDraft = ref({
  title: '',
  shop: '',
  itemName: '',
  itemType: 'food',
  content: '',
  images: [],
})

const menuOpen = ref(false)
const menuLoading = ref(false)
const menuDraft = ref({ name: '', type: 'food', introduction: '' })

const commentsOpen = ref(false)
const commentText = ref('')
const commentLoading = ref(false)

const isLoggedIn = computed(() => Boolean(authUser.value && localStorage.getItem('bscm_token')))
const currentUserId = computed(() => authUser.value?.id)
const favoriteIds = computed(() => new Set(favoriteShops.value.map((shop) => String(shop.id))))

const visibleShops = computed(() => {
  const source = viewMode.value === 'food' ? shops.value : drinkShops.value
  const keyword = search.value.trim().toLowerCase()
  if (!keyword) return source
  return source.filter((shop) =>
    [shop.name, shop.address, shop.category, shop.businessArea, shop.district]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(keyword)),
  )
})

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem('bscm_user') || 'null')
  } catch {
    return null
  }
}

function showToast(message) {
  toast.value = message
  clearTimeout(toastTimer.value)
  toastTimer.value = setTimeout(() => {
    toast.value = ''
  }, 3200)
}

function normalizeShop(shop) {
  const menuItems = Array.isArray(shop.menuItems) ? shop.menuItems : []
  const uniqueMenuItems = [...new Map(
    menuItems.map((item) => [`${item.type}-${item.id}-${item.name}`, item]),
  ).values()]
  return {
    ...shop,
    id: shop.id ?? shop.shopId ?? `amap-${shop.amapId || `${shop.longitude}-${shop.latitude}`}`,
    menuItems: uniqueMenuItems,
    favorite: Boolean(shop.favorite),
    source: shop.source || (shop.amapId ? 'amap' : 'database'),
  }
}

function shopImage(shop) {
  if (shop?.coverImage) return shop.coverImage
  const numericId = Number(shop?.id)
  const index = Number.isFinite(numericId) ? Math.abs(numericId) % fallbackShopImages.length : 0
  return fallbackShopImages[index]
}

function avatarUrl(user, seed = '用户') {
  if (user?.avatar && !String(user.avatar).includes('example.com')) return user.avatar
  const letter = String(user?.nickname || user?.authorName || seed).slice(0, 1)
  return `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96"><rect width="96" height="96" rx="48" fill="#e7f0ec"/><text x="48" y="59" text-anchor="middle" font-family="Arial" font-size="38" font-weight="700" fill="#27564d">${letter}</text></svg>`,
  )}`
}

function noteImages(note) {
  const images = Array.isArray(note?.images) ? note.images : []
  return [...new Set([...images, note?.image].filter((image) => typeof image === 'string' && image.trim()))]
}

function noteView(note) {
  return {
    ...note,
    author: note.authorName || `用户${note.userId || ''}`,
    avatar: avatarUrl(note, note.authorName),
    time: note.publishedAt ? formatDate(note.publishedAt) : '刚刚',
    text: note.content || '',
    itemName: note.itemName || '',
    images: noteImages(note),
    comments: note.comments || 0,
  }
}

function formatDate(value) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'short', day: 'numeric' })
}

function handleApiError(error, fallback = '请求失败，请稍后再试') {
  if (error?.status === 401) {
    logout(false)
    openAuth('login')
    showToast('登录状态已失效，请重新登录')
    return
  }
  showToast(error?.message || fallback)
}

function outsideChina(longitude, latitude) {
  return longitude < 72.004 || longitude > 137.8347 || latitude < 0.8293 || latitude > 55.8271
}

function transformLatitude(longitude, latitude) {
  let result =
    -100 +
    2 * longitude +
    3 * latitude +
    0.2 * latitude * latitude +
    0.1 * longitude * latitude +
    0.2 * Math.sqrt(Math.abs(longitude))
  result += ((20 * Math.sin(6 * longitude * Math.PI) + 20 * Math.sin(2 * longitude * Math.PI)) * 2) / 3
  result += ((20 * Math.sin(latitude * Math.PI) + 40 * Math.sin((latitude / 3) * Math.PI)) * 2) / 3
  result += ((160 * Math.sin((latitude / 12) * Math.PI) + 320 * Math.sin((latitude * Math.PI) / 30)) * 2) / 3
  return result
}

function transformLongitude(longitude, latitude) {
  let result =
    300 +
    longitude +
    2 * latitude +
    0.1 * longitude * longitude +
    0.1 * longitude * latitude +
    0.1 * Math.sqrt(Math.abs(longitude))
  result += ((20 * Math.sin(6 * longitude * Math.PI) + 20 * Math.sin(2 * longitude * Math.PI)) * 2) / 3
  result += ((20 * Math.sin(longitude * Math.PI) + 40 * Math.sin((longitude / 3) * Math.PI)) * 2) / 3
  result += ((150 * Math.sin((longitude / 12) * Math.PI) + 300 * Math.sin((longitude / 30) * Math.PI)) * 2) / 3
  return result
}

function toAmapCoordinates(longitude, latitude) {
  if (outsideChina(longitude, latitude)) return { longitude, latitude }

  const adjustedLongitude = longitude - 105
  const adjustedLatitude = latitude - 35
  const earthRadius = 6378245
  const eccentricity = 0.00669342162296594323
  const latitudeRadians = (latitude / 180) * Math.PI
  const magic = 1 - eccentricity * Math.sin(latitudeRadians) ** 2
  const sqrtMagic = Math.sqrt(magic)
  const latitudeOffset =
    (transformLatitude(adjustedLongitude, adjustedLatitude) * 180) /
    (((earthRadius * (1 - eccentricity)) / (magic * sqrtMagic)) * Math.PI)
  const longitudeOffset =
    (transformLongitude(adjustedLongitude, adjustedLatitude) * 180) /
    ((earthRadius / sqrtMagic) * Math.cos(latitudeRadians) * Math.PI)

  return {
    longitude: Number((longitude + longitudeOffset).toFixed(6)),
    latitude: Number((latitude + latitudeOffset).toFixed(6)),
  }
}

function classifyCategory(name, type) {
  const text = `${name || ''} ${type || ''}`
  const typeText = String(type || '')
  const categories = [
    ['烧烤', '烧烤'],
    ['火锅', '火锅'],
    ['咖啡', '咖啡'],
    ['奶茶', '奶茶'],
    ['茶饮', '茶饮'],
    ['甜品', '甜品'],
    ['面包', '烘焙面包'],
    ['披萨', '披萨'],
    ['汉堡', '汉堡快餐'],
    ['快餐', '快餐'],
    ['小吃', '小吃'],
    ['粉', '粉面'],
    ['面', '面食'],
    ['日料', '日料'],
    ['寿司', '寿司'],
    ['西餐', '西餐'],
    ['餐厅', '餐厅'],
    ['饭店', '中餐'],
  ]
  return categories.find(([keyword]) => text.includes(keyword))?.[1] || typeText.split(';')[1] || typeText || '餐饮店'
}

function coordinatesFromAmap(value) {
  if (!value) return [null, null]
  if (typeof value === 'string') return value.split(',', 2)
  if (Array.isArray(value)) return [value[0], value[1]]
  if (typeof value.getLng === 'function' && typeof value.getLat === 'function') {
    return [value.getLng(), value.getLat()]
  }
  return [value.lng ?? value.longitude ?? null, value.lat ?? value.latitude ?? null]
}

function mapAmapPoi(poi) {
  const [longitude, latitude] = coordinatesFromAmap(poi?.location)
  const [navigationLongitude, navigationLatitude] = coordinatesFromAmap(
    poi?.entr_location || poi?.navi?.entr_location,
  )
  const type = poi?.type || ''
  return normalizeShop({
    amapId: poi?.id,
    name: poi?.name,
    type,
    category: classifyCategory(poi?.name, type),
    typecode: poi?.typecode,
    address: poi?.address,
    province: poi?.pname || poi?.province,
    city: poi?.cityname || poi?.city,
    district: poi?.adname,
    longitude: longitude || null,
    latitude: latitude || null,
    distanceMeters: poi?.distance != null ? Number(poi.distance) : null,
    telephone: poi?.tel || poi?.business?.tel,
    businessArea: poi?.business_area || poi?.business?.business_area,
    navigationLongitude: navigationLongitude || null,
    navigationLatitude: navigationLatitude || null,
    source: 'amap',
  })
}

async function fetchAmapNearby(kind, current) {
  const AMap = await loadAmap({
    apiKey: amapJsApiKey,
    securityJsCode: amapSecurityJsCode,
    plugins: ['AMap.PlaceSearch'],
  })
  const type = kind === 'food' ? '050100|050200|050300|050400' : '050500|050600|050700'
  return new Promise((resolve, reject) => {
    const placeSearch = new AMap.PlaceSearch({
      pageSize: 25,
      pageIndex: 1,
      type,
      extensions: 'all',
    })
    placeSearch.searchNearBy('', [current.longitude, current.latitude], 5000, (status, result) => {
      if (status !== 'complete') {
        reject(new Error(result?.info || '高德地图检索失败'))
        return
      }
      resolve((Array.isArray(result?.poiList?.pois) ? result.poiList.pois : []).map(mapAmapPoi))
    })
  })
}

async function fetchBackendNearby(kind, current) {
  const params = new URLSearchParams({
    longitude: String(current.longitude),
    latitude: String(current.latitude),
    radius: '5000',
  })
  const result = await request(`${nearbyEndpoint(kind)}?${params}`)
  return Array.isArray(result) ? result.map(normalizeShop) : []
}

async function fetchNearbyShops(kind, current) {
  if (!amapJsApiKey) return fetchBackendNearby(kind, current)

  try {
    return await fetchAmapNearby(kind, current)
  } catch (amapError) {
    try {
      return await fetchBackendNearby(kind, current)
    } catch (backendError) {
      throw new Error(`${amapError.message}；${backendError.message}`)
    }
  }
}

function getLocation({ force = false } = {}) {
  if (!force && location.value) return Promise.resolve(location.value)
  if (!navigator.geolocation) {
    locationError.value = '当前浏览器不支持定位，请换用支持定位的浏览器。'
    return Promise.reject(new Error(locationError.value))
  }
  return new Promise((resolve, reject) => {
    navigator.geolocation.getCurrentPosition(
      (position) => {
        location.value = toAmapCoordinates(position.coords.longitude, position.coords.latitude)
        locationError.value = ''
        nearbyError.value = ''
        resolve(location.value)
      },
      (error) => {
        locationError.value =
          error.code === 1
            ? '请允许浏览器获取位置，才能加载附近店铺。'
            : '暂时无法获取当前位置，请稍后重试。'
        reject(error)
      },
      { enableHighAccuracy: false, timeout: 8000, maximumAge: 300000 },
    )
  })
}

function nearbyEndpoint(kind) {
  return kind === 'food'
    ? '/api/recommendations/food-shops'
    : '/api/recommendations/nearby-shops'
}

function setNearbyShops(kind, list) {
  if (kind === 'food') shops.value = list
  else drinkShops.value = list
}

async function loadFallbackShops(kind) {
  const localResult = await request('/api/recommendations/shops')
  const localShops = (Array.isArray(localResult) ? localResult : []).map((shop) =>
    normalizeShop({
      ...shop,
      source: 'database',
      address: shop.address || '后端数据库店铺',
    }),
  )
  const localList =
    kind === 'drink'
      ? localShops.filter((shop) => shop.menuItems.some((item) => item.type === 'drink'))
      : localShops
  setNearbyShops(kind, kind === 'drink' ? (localList.length ? localList : localShops) : localList)
}

async function loadNearby(kind = viewMode.value, { forceLocation = false } = {}) {
  const loading = kind === 'food' ? loadingShops : loadingDrinks
  loading.value = true
  nearbyError.value = ''
  try {
    const current = await getLocation({ force: forceLocation })
    const list = await fetchNearbyShops(kind, current)
    setNearbyShops(kind, list)
    if (!list.length) nearbyError.value = '高德地图暂未检索到附近符合条件的店铺。'
  } catch (nearbyRequestError) {
    try {
      await loadFallbackShops(kind)
      nearbyError.value =
        nearbyRequestError?.message || '高德地图检索暂不可用，当前展示后端数据库中的店铺。'
    } catch (fallbackError) {
      setNearbyShops(kind, [])
      nearbyError.value = ''
      handleApiError(
        fallbackError,
        locationError.value || nearbyRequestError?.message || '附近店铺加载失败',
      )
    }
  } finally {
    loading.value = false
  }
}

async function loadNotes() {
  loadingNotes.value = true
  try {
    const result = await request('/api/comment/list')
    notes.value = (Array.isArray(result) ? result : []).map(noteView)
  } catch (error) {
    handleApiError(error, '社区笔记加载失败')
  } finally {
    loadingNotes.value = false
  }
}

async function loadFavorites() {
  if (!isLoggedIn.value) {
    favoriteShops.value = []
    return
  }
  try {
    const result = await request('/api/favorites')
    favoriteShops.value = (Array.isArray(result) ? result : []).map(normalizeShop)
  } catch (error) {
    handleApiError(error, '收藏加载失败')
  }
}

async function selectTab(tab) {
  activeTab.value = tab
  selectedShop.value = null
  selectedNote.value = null
  selectedItem.value = null
  window.scrollTo({ top: 0, behavior: 'smooth' })
  if (tab === 'community' && !notes.value.length) await loadNotes()
  if (tab === 'profile') await loadFavorites()
  if (tab === 'recommend' && viewMode.value === 'food' && !shops.value.length) await loadNearby('food')
}

async function changeViewMode(mode) {
  viewMode.value = mode
  search.value = ''
  if (mode === 'food' && !shops.value.length) await loadNearby('food')
  if (mode === 'drink' && !drinkShops.value.length) await loadNearby('drink')
}

async function openShop(shop) {
  selectedShop.value = { ...normalizeShop(shop) }
  selectedItem.value = null
  window.scrollTo({ top: 0, behavior: 'smooth' })
  if (!location.value) getLocation().catch(() => {})
  if (selectedShop.value.menuItems.length || !Number.isFinite(Number(selectedShop.value.id))) return
  loadingMenu.value = true
  try {
    const menu = await request(`/api/recommendations/shops/${selectedShop.value.id}/menu-items`)
    selectedShop.value.menuItems = Array.isArray(menu) ? menu : []
  } catch (error) {
    handleApiError(error, '菜单加载失败')
  } finally {
    loadingMenu.value = false
  }
}

function closeShop() {
  selectedShop.value = null
  selectedItem.value = null
}

async function openMenuItem(item) {
  selectedItem.value = { ...item, loading: true }
  itemNotes.value = []
  try {
    const detail = await request(`/api/recommendations/menu-items/${item.type}/${item.id}`)
    selectedItem.value = { ...detail, loading: false }
    const articleIds = new Set((detail?.articleIds || []).map(String))
    itemNotes.value = notes.value.filter((note) => articleIds.has(String(note.id)))
  } catch (error) {
    selectedItem.value = null
    handleApiError(error, '菜品详情加载失败')
  }
}

function isFavorite(shop) {
  return favoriteIds.value.has(String(shop?.id))
}

async function toggleFavorite(shop) {
  if (!isLoggedIn.value) {
    openAuth('login')
    return
  }
  if (!Number.isFinite(Number(shop?.id))) {
    showToast('当前店铺暂时不能收藏')
    return
  }
  const favorite = isFavorite(shop)
  try {
    await request(`/api/favorites/${encodeURIComponent(shop.id)}`, {
      method: favorite ? 'DELETE' : 'POST',
    })
    if (favorite) {
      favoriteShops.value = favoriteShops.value.filter((item) => String(item.id) !== String(shop.id))
    } else {
      favoriteShops.value.unshift({ ...normalizeShop(shop), favorite: true })
    }
    shop.favorite = !favorite
    showToast(favorite ? '已取消收藏' : '已收藏店铺')
  } catch (error) {
    handleApiError(error, '收藏操作失败')
  }
}

function openAuth(mode = 'login') {
  authMode.value = mode
  authOpen.value = true
}

async function openAiAssistant() {
  if (!isLoggedIn.value) {
    openAuth('login')
    showToast('登录后即可使用 AI 助手')
    return
  }

  aiOpen.value = true
  aiSessionLoading.value = true
  aiQuestion.value = ''
  aiConversationId.value = null
  aiMessages.value = []
  aiModel.value = ''

  try {
    const session = await request('/api/ai/sessions', {
      method: 'POST',
      body: JSON.stringify({ title: '新对话' }),
    })
    aiConversationId.value = session?.id || null
    if (!aiConversationId.value) throw new Error('AI 会话创建失败')
  } catch (error) {
    aiOpen.value = false
    handleApiError(error, 'AI 会话创建失败，请稍后重试')
  } finally {
    aiSessionLoading.value = false
  }
}

function closeAiAssistant() {
  if (!aiLoading.value && !aiSessionLoading.value) aiOpen.value = false
}

async function submitAiQuery() {
  const question = aiQuestion.value.trim()
  if (!question) {
    showToast('请输入想查询的内容')
    return
  }
  if (question.length > 4000) {
    showToast('查询内容不能超过 4000 字')
    return
  }
  if (!aiConversationId.value) {
    showToast('AI 会话尚未准备好，请稍后重试')
    return
  }

  aiLoading.value = true
  aiQuestion.value = ''
  aiMessages.value.push({ role: 'user', content: question })
  try {
    const payload = { message: question, conversationId: String(aiConversationId.value) }
    if (location.value) {
      payload.longitude = location.value.longitude
      payload.latitude = location.value.latitude
      payload.radius = 5000
      payload.type = 'all'
    }
    const result = await request('/api/ai/query', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
    const answer = result?.message || ''
    aiModel.value = result?.model || ''
    if (answer) {
      aiMessages.value.push({ role: 'assistant', content: answer })
    } else {
      showToast('AI 暂未返回有效内容')
    }
  } catch (error) {
    aiMessages.value.pop()
    aiQuestion.value = question
    handleApiError(error, 'AI 服务暂时不可用，请稍后重试')
  } finally {
    aiLoading.value = false
  }
}

function switchAuth() {
  authMode.value = authMode.value === 'login' ? 'register' : 'login'
}

function closeAuth() {
  if (!authLoading.value) authOpen.value = false
}

async function submitAuth() {
  const form = authForm.value
  if (authMode.value === 'login') {
    if (!form.identifier.trim() || !form.password) {
      showToast('请输入账号或手机号和密码')
      return
    }
  } else if (
    !form.nickname.trim() ||
    !form.account.trim() ||
    !form.phone.trim() ||
    !form.password ||
    !form.confirmPassword
  ) {
    showToast('请完整填写注册信息')
    return
  } else if (form.password !== form.confirmPassword) {
    showToast('两次输入的密码不一致')
    return
  }

  authLoading.value = true
  try {
    const payload =
      authMode.value === 'login'
        ? { identifier: form.identifier.trim(), password: form.password }
        : {
            nickname: form.nickname.trim(),
            account: form.account.trim(),
            phone: form.phone.trim(),
            password: form.password,
            confirmPassword: form.confirmPassword,
          }
    const result = await request(`/api/user/${authMode.value}`, {
      method: 'POST',
      body: JSON.stringify(payload),
    })
    localStorage.setItem('bscm_token', result.token)
    localStorage.setItem('bscm_user', JSON.stringify(result.user))
    authUser.value = result.user
    authOpen.value = false
    authForm.value.password = ''
    authForm.value.confirmPassword = ''
    await loadFavorites()
    showToast(authMode.value === 'login' ? '登录成功，欢迎回来' : '注册成功，欢迎加入拾光美食')
  } catch (error) {
    handleApiError(error, '认证失败')
  } finally {
    authLoading.value = false
  }
}

function logout(showMessage = true) {
  localStorage.removeItem('bscm_token')
  localStorage.removeItem('bscm_user')
  authUser.value = null
  favoriteShops.value = []
  aiOpen.value = false
  aiConversationId.value = null
  aiMessages.value = []
  aiQuestion.value = ''
  if (showMessage) showToast('已退出登录')
}

function openComposer() {
  if (!isLoggedIn.value) {
    openAuth('login')
    return
  }
  noteDraft.value = {
    title: '',
    shop: selectedShop.value?.name || '',
    itemName: selectedItem.value?.name || '',
    itemType: selectedItem.value?.type || 'food',
    content: '',
    images: [],
  }
  composerOpen.value = true
}

function closeComposer() {
  if (!composerLoading.value) composerOpen.value = false
  if (fileInput.value) fileInput.value.value = ''
}

function readImage(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result)
    reader.onerror = () => reject(new Error('图片读取失败'))
    reader.readAsDataURL(file)
  })
}

async function handleImageChange(event) {
  const files = Array.from(event.target.files || [])
  if (!files.length) return
  if (files.some((file) => !file.type.startsWith('image/'))) {
    showToast('请选择图片文件')
    return
  }
  if (files.some((file) => file.size > 5 * 1024 * 1024)) {
    showToast('单张图片不能超过 5MB')
    return
  }
  const remaining = 9 - noteDraft.value.images.length
  try {
    const images = await Promise.all(files.slice(0, remaining).map(readImage))
    noteDraft.value.images.push(...images)
    if (files.length > remaining) showToast('一篇笔记最多添加 9 张图片')
  } catch (error) {
    showToast(error.message)
  } finally {
    if (fileInput.value) fileInput.value.value = ''
  }
}

function removeDraftImage(index) {
  noteDraft.value.images.splice(index, 1)
}

async function submitNote() {
  const draft = noteDraft.value
  if (!draft.title.trim() || !draft.itemName.trim() || !draft.content.trim()) {
    showToast('请填写标题、美食或饮品名称和笔记内容')
    return
  }
  if (!draft.images.length) {
    showToast('请至少添加一张照片')
    return
  }
  composerLoading.value = true
  try {
    const created = await request('/api/comment/send', {
      method: 'PUT',
      body: JSON.stringify({
        title: draft.title.trim(),
        itemName: draft.itemName.trim(),
        itemType: draft.itemType,
        content: draft.content.trim(),
        image: draft.images[0],
        images: draft.images,
        status: true,
      }),
    })
    notes.value.unshift(noteView(created))
    closeComposer()
    showToast('笔记已发布，已同步到社区')
  } catch (error) {
    handleApiError(error, '笔记发布失败')
  } finally {
    composerLoading.value = false
  }
}

async function openNote(note) {
  selectedNote.value = { ...note }
  comments.value = []
  window.scrollTo({ top: 0, behavior: 'smooth' })
  await loadComments(note)
}

async function loadComments(note) {
  loadingComments.value = true
  try {
    const result = await request(`/api/comment/${note.id}/comments`)
    comments.value = Array.isArray(result) ? result : []
    note.comments = comments.value.length
  } catch (error) {
    handleApiError(error, '评论加载失败')
  } finally {
    loadingComments.value = false
  }
}

function openComments(note) {
  commentsOpen.value = true
  selectedNote.value = note
  commentText.value = ''
  loadComments(note)
}

function closeComments() {
  commentsOpen.value = false
  commentText.value = ''
}

async function submitComment() {
  if (!isLoggedIn.value) {
    openAuth('login')
    return
  }
  if (!commentText.value.trim() || !selectedNote.value) {
    showToast('请先填写评论内容')
    return
  }
  commentLoading.value = true
  try {
    const created = await request('/api/comment/comment', {
      method: 'POST',
      body: JSON.stringify({
        articleId: selectedNote.value.id,
        content: commentText.value.trim(),
      }),
    })
    comments.value.push(created)
    selectedNote.value.comments = comments.value.length
    commentText.value = ''
    showToast('评论已发送')
  } catch (error) {
    handleApiError(error, '评论发送失败')
  } finally {
    commentLoading.value = false
  }
}

async function deleteNote(note) {
  if (!isLoggedIn.value) return openAuth('login')
  if (String(note.userId) !== String(currentUserId.value)) {
    showToast('只能删除自己发布的笔记')
    return
  }
  if (!window.confirm('确定删除这篇笔记吗？')) return
  try {
    await request('/api/comment/delete', {
      method: 'DELETE',
      body: JSON.stringify({ id: note.id }),
    })
    notes.value = notes.value.filter((item) => item.id !== note.id)
    if (selectedNote.value?.id === note.id) selectedNote.value = null
    showToast('笔记已删除')
  } catch (error) {
    handleApiError(error, '笔记删除失败')
  }
}

function canDeleteComment(comment, note) {
  return (
    isLoggedIn.value &&
    (String(comment.userId) === String(currentUserId.value) ||
      String(note?.userId) === String(currentUserId.value))
  )
}

async function deleteComment(comment, note) {
  if (!canDeleteComment(comment, note) || !window.confirm('确定删除这条评论吗？')) return
  try {
    await request(`/api/comment/comment/${comment.id}`, { method: 'DELETE' })
    comments.value = comments.value.filter((item) => item.id !== comment.id)
    note.comments = comments.value.length
    showToast('评论已删除')
  } catch (error) {
    handleApiError(error, '评论删除失败')
  }
}

function openMenuComposer() {
  if (!isLoggedIn.value) return openAuth('login')
  menuDraft.value = { name: '', type: 'food', introduction: '' }
  menuOpen.value = true
}

async function submitMenuItem() {
  if (!selectedShop.value || !menuDraft.value.name.trim()) {
    showToast('请填写菜品或饮品名称')
    return
  }
  menuLoading.value = true
  try {
    const item = await request(`/api/recommendations/shops/${selectedShop.value.id}/menu-items`, {
      method: 'POST',
      body: JSON.stringify({
        name: menuDraft.value.name.trim(),
        type: menuDraft.value.type,
        introduction: menuDraft.value.introduction.trim() || null,
      }),
    })
    selectedShop.value.menuItems.push(item)
    menuOpen.value = false
    showToast('菜单已补充，感谢你的分享')
  } catch (error) {
    handleApiError(error, '菜单补充失败')
  } finally {
    menuLoading.value = false
  }
}

function scrollToTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(async () => {
  await Promise.all([loadNotes(), loadFavorites()])
  await loadNearby('food')
  await nextTick()
})
</script>

<template>
  <div class="sg-app">
    <header class="sg-topbar">
      <button class="sg-brand" type="button" @click="selectTab('recommend')">
        <span class="sg-brand-mark"><img :src="heroLogo" alt="" /></span>
        <span><strong>拾光美食</strong><small>找到喜欢的美食与饮品</small></span>
      </button>

      <nav class="sg-nav" aria-label="主导航">
        <button :class="{ active: activeTab === 'recommend' }" type="button" @click="selectTab('recommend')"><i class="fa-solid fa-compass"></i> 发现</button>
        <button :class="{ active: activeTab === 'community' }" type="button" @click="selectTab('community')"><i class="fa-solid fa-book-open"></i> 社区</button>
        <button :class="{ active: activeTab === 'profile' }" type="button" @click="selectTab('profile')"><i class="fa-solid fa-user"></i> 我的</button>
      </nav>

      <div class="sg-account">
        <button class="sg-ai-btn" type="button" @click="openAiAssistant"><i class="fa-solid fa-wand-magic-sparkles"></i><span>AI 助手</span></button>
        <template v-if="isLoggedIn">
          <button class="sg-user-profile" type="button" aria-label="打开个人主页" @click="selectTab('profile')">
            <img :src="avatarUrl(authUser)" :alt="authUser.nickname" class="sg-avatar" />
            <span class="sg-user-name">{{ authUser.nickname }}</span>
          </button>
          <button class="sg-text-btn" type="button" @click="logout()">退出</button>
        </template>
        <button v-else class="sg-text-btn" type="button" @click="openAuth('login')">登录</button>
      </div>
    </header>

    <main class="sg-main">
      <template v-if="selectedNote">
        <section class="sg-detail-page sg-note-page">
          <button class="sg-back-btn" type="button" @click="selectedNote = null"><i class="fa-solid fa-arrow-left"></i> 返回社区</button>
          <article class="sg-note-detail">
            <div v-if="noteImages(selectedNote).length" class="sg-note-cover"><img :src="noteImages(selectedNote)[0]" :alt="selectedNote.title" /></div>
            <div class="sg-note-body">
              <div class="sg-author"><img :src="avatarUrl(selectedNote, selectedNote.author)" :alt="selectedNote.author" /><div><strong>{{ selectedNote.author }}</strong><small>{{ selectedNote.time }}</small></div></div>
              <div class="sg-note-tags"><span v-if="selectedNote.itemName"><i class="fa-solid fa-utensils"></i>{{ selectedNote.itemName }}</span><span><i class="fa-solid fa-book-open"></i> 社区笔记</span></div>
              <h1>{{ selectedNote.title || '未命名笔记' }}</h1>
              <p class="sg-note-text">{{ selectedNote.text }}</p>
              <div v-if="noteImages(selectedNote).length > 1" class="sg-image-strip"><img v-for="(image, index) in noteImages(selectedNote).slice(1)" :key="`${selectedNote.id}-${index}`" :src="image" alt="笔记配图" /></div>
              <div class="sg-note-actions"><button type="button" @click="openComments(selectedNote)"><i class="fa-regular fa-comment"></i> {{ selectedNote.comments || 0 }} 条评论</button><button v-if="String(selectedNote.userId) === String(currentUserId)" type="button" @click="deleteNote(selectedNote)"><i class="fa-regular fa-trash-can"></i> 删除</button></div>
            </div>
          </article>
          <section class="sg-comments-section">
            <div class="sg-section-title compact"><div><span class="sg-kicker">DISCUSSION</span><h2>评论</h2></div><span>{{ comments.length }} 条</span></div>
            <p v-if="loadingComments" class="sg-empty">正在加载评论...</p>
            <p v-else-if="!comments.length" class="sg-empty">还没有评论，来分享你的看法吧。</p>
            <div v-else class="sg-comment-list">
              <div v-for="comment in comments" :key="comment.id" class="sg-comment"><img :src="avatarUrl(comment, comment.authorName)" :alt="comment.authorName || '用户'" /><div class="sg-comment-content"><div class="sg-comment-heading"><strong>{{ comment.authorName || `用户${comment.userId}` }}</strong><button v-if="canDeleteComment(comment, selectedNote)" type="button" @click="deleteComment(comment, selectedNote)" aria-label="删除评论"><i class="fa-regular fa-trash-can"></i></button></div><small>{{ comment.publishedAt ? formatDate(comment.publishedAt) : '刚刚' }}</small><p>{{ comment.content }}</p></div></div>
            </div>
            <textarea v-model="commentText" rows="3" maxlength="2000" placeholder="写下你的评论..." @focus="isLoggedIn || openAuth('login')"></textarea>
            <button class="sg-primary-btn" type="button" :disabled="commentLoading" @click="submitComment">{{ commentLoading ? '发送中...' : '发表评论' }}</button>
          </section>
        </section>
      </template>

      <template v-else-if="selectedShop">
        <section class="sg-detail-page">
          <button class="sg-back-btn" type="button" @click="closeShop"><i class="fa-solid fa-arrow-left"></i> 返回发现</button>
          <div class="sg-shop-hero" :style="{ backgroundImage: `linear-gradient(120deg, rgba(20, 45, 39, .2), rgba(20, 45, 39, .85)), url('${shopImage(selectedShop)}')` }">
            <button class="sg-round-btn" type="button" :aria-label="isFavorite(selectedShop) ? '取消收藏' : '收藏店铺'" @click="toggleFavorite(selectedShop)"><i :class="isFavorite(selectedShop) ? 'fa-solid fa-heart' : 'fa-regular fa-heart'"></i></button>
            <div><span class="sg-kicker light">SHOP PROFILE</span><h1>{{ selectedShop.name }}</h1><p><i class="fa-solid fa-location-dot"></i>{{ selectedShop.address || selectedShop.businessArea || selectedShop.category || '附近美食店铺' }}</p></div>
          </div>
          <div class="sg-detail-grid">
            <section class="sg-panel">
              <div class="sg-section-title compact"><div><span class="sg-kicker">MENU</span><h2>店内菜单</h2></div><button class="sg-outline-btn" type="button" @click="openMenuComposer"><i class="fa-solid fa-plus"></i> 补充菜单</button></div>
              <p v-if="selectedShop.type" class="sg-muted">{{ selectedShop.type }}</p>
              <p v-if="selectedShop.telephone" class="sg-muted">电话：{{ selectedShop.telephone }}</p>
              <p v-if="loadingMenu" class="sg-empty">正在加载菜单...</p>
              <p v-else-if="!selectedShop.menuItems.length" class="sg-empty">暂无菜单信息，欢迎补充你看到的菜品或饮品。</p>
              <div v-else class="sg-menu-grid">
                <button v-for="item in selectedShop.menuItems" :key="`${item.type}-${item.id}`" class="sg-menu-item" type="button" @click="openMenuItem(item)"><span class="sg-menu-icon">{{ item.type === 'drink' ? '饮' : '食' }}</span><span><strong>{{ item.name }}</strong><small>{{ item.type === 'drink' ? '饮品' : '食物' }} · {{ item.status === 1 ? '在售' : '暂停售卖' }}</small><em>{{ item.introduction || '暂无介绍' }}</em></span><i class="fa-solid fa-arrow-up-right-from-square"></i></button>
              </div>
            </section>
            <aside class="sg-detail-side">
              <section class="sg-panel sg-side-panel"><span class="sg-kicker">NEARBY</span><h2>继续探索附近</h2><p>回到发现页，换一个分类，看看当前位置周边还有什么值得去的地方。</p><button class="sg-primary-btn" type="button" @click="closeShop">浏览附近店铺 <i class="fa-solid fa-arrow-right"></i></button></section>
              <ShopMap :shop="selectedShop" :current-location="location" :api-key="amapJsApiKey" :security-js-code="amapSecurityJsCode" />
            </aside>
          </div>
        </section>
      </template>

      <template v-else>
        <section v-if="activeTab === 'recommend'" class="sg-page-section">
          <section class="sg-hero" :style="{ backgroundImage: `linear-gradient(90deg, rgba(21, 48, 42, .92), rgba(21, 48, 42, .44)), url('${heroImage}')` }">
            <div><span class="sg-kicker light">TODAY'S DISCOVERY</span><h1>把每一次觅食，<br />变成值得记住的时光。</h1><p>基于你所在的位置，发现附近的食品店与饮品店。</p><button class="sg-hero-btn" type="button" @click="loadNearby(viewMode, { forceLocation: true })"><i class="fa-solid fa-location-crosshairs"></i> 重新定位</button></div>
            <div class="sg-hero-mark"><img :src="heroLogo" alt="" /><span>拾光</span></div>
          </section>
          <div v-if="locationError || nearbyError" class="sg-location-notice"><i class="fa-solid fa-location-dot"></i><span>{{ locationError || nearbyError }}</span><button type="button" @click="loadNearby(viewMode, { forceLocation: true })">重新获取位置</button></div>
          <div class="sg-section-title"><div><span class="sg-kicker">DISCOVER NEARBY</span><h1>附近有什么好吃的</h1><p v-if="location">以当前位置为中心，探索 5000 米内的好店。</p><p v-else>允许定位后，推荐会根据你的当前位置更新。</p></div><button class="sg-outline-btn" type="button" @click="loadNearby(viewMode, { forceLocation: true })"><i class="fa-solid fa-rotate"></i> 刷新</button></div>
          <div class="sg-toolbar"><label class="sg-search"><i class="fa-solid fa-magnifying-glass"></i><input v-model="search" :placeholder="viewMode === 'food' ? '搜索食品店或区域' : '搜索饮品店或区域'" /></label><div class="sg-segmented"><button :class="{ active: viewMode === 'food' }" type="button" @click="changeViewMode('food')">食品店铺</button><button :class="{ active: viewMode === 'drink' }" type="button" @click="changeViewMode('drink')">附近饮品</button></div></div>
          <p v-if="(viewMode === 'food' && loadingShops) || (viewMode === 'drink' && loadingDrinks)" class="sg-empty">正在获取附近店铺...</p>
          <p v-else-if="!location && !locationError && !nearbyError" class="sg-empty">正在请求当前位置...</p>
          <p v-else-if="!visibleShops.length" class="sg-empty">附近 5000 米内暂时没有匹配的店铺。</p>
          <div v-else class="sg-shop-grid">
            <article v-for="shop in visibleShops" :key="shop.id" class="sg-shop-card" @click="openShop(shop)">
              <div class="sg-card-image"><img :src="shopImage(shop)" :alt="shop.name" /><span>{{ shop.category || (viewMode === 'food' ? '食品店' : '饮品店') }}</span><button type="button" :aria-label="isFavorite(shop) ? '取消收藏' : '收藏店铺'" @click.stop="toggleFavorite(shop)"><i :class="isFavorite(shop) ? 'fa-solid fa-heart' : 'fa-regular fa-heart'"></i></button></div>
              <div class="sg-card-body"><div class="sg-card-heading"><h3>{{ shop.name }}</h3><i class="fa-solid fa-arrow-up-right-from-square"></i></div><p><i class="fa-solid fa-location-dot"></i>{{ shop.address || shop.businessArea || shop.district || '附近' }}</p><small>{{ shop.distanceMeters != null ? `${shop.distanceMeters} 米内` : '店铺信息待完善' }} · {{ shop.source === 'amap' ? '高德地图数据' : '本地店铺数据' }}</small></div>
            </article>
          </div>
        </section>

        <section v-else-if="activeTab === 'community'" class="sg-page-section">
          <div class="sg-section-title"><div><span class="sg-kicker">COMMUNITY NOTES</span><h1>把喜欢的味道，<br />留给下一次出发。</h1><p>记录真实体验，也看看别人的私藏推荐。</p></div><button class="sg-primary-btn" type="button" @click="openComposer"><i class="fa-solid fa-pen"></i> 写笔记</button></div>
          <div v-if="loadingNotes" class="sg-empty">正在加载社区笔记...</div>
          <div v-else-if="!notes.length" class="sg-empty sg-empty-box"><i class="fa-regular fa-image"></i><strong>还没有社区笔记</strong><span>成为第一个分享美食体验的人吧。</span><button class="sg-primary-btn" type="button" @click="openComposer">发布第一篇笔记</button></div>
          <div v-else class="sg-note-grid">
            <article v-for="note in notes" :key="note.id" class="sg-note-card" @click="openNote(note)">
              <div v-if="noteImages(note).length" class="sg-note-card-image"><img :src="noteImages(note)[0]" :alt="note.title" /><span v-if="noteImages(note).length > 1">+{{ noteImages(note).length - 1 }}</span></div>
              <div class="sg-note-card-body"><div class="sg-author"><img :src="note.avatar" :alt="note.author" /><div><strong>{{ note.author }}</strong><small>{{ note.time }}</small></div><button v-if="String(note.userId) === String(currentUserId)" type="button" @click.stop="deleteNote(note)" aria-label="删除笔记"><i class="fa-regular fa-trash-can"></i></button></div><h2>{{ note.title || '未命名笔记' }}</h2><p>{{ note.text }}</p><div class="sg-note-card-footer"><span v-if="note.itemName"><i class="fa-solid fa-utensils"></i>{{ note.itemName }}</span><span><i class="fa-regular fa-comment"></i>{{ note.comments || 0 }}</span></div></div>
            </article>
          </div>
        </section>

        <section v-else class="sg-page-section">
          <div class="sg-profile-cover"></div>
          <section v-if="isLoggedIn" class="sg-profile-head sg-panel"><img :src="avatarUrl(authUser)" :alt="authUser.nickname" class="sg-profile-avatar" /><div><span class="sg-kicker">MY SPACE</span><h1>{{ authUser.nickname }}</h1><p>账号：{{ authUser.account }}</p><small>记录每一次美食与饮品收藏。</small></div><button class="sg-outline-btn" type="button" @click="showToast('编辑资料功能即将开放')"><i class="fa-solid fa-gear"></i> 编辑资料</button></section>
          <section v-else class="sg-guest sg-panel"><span class="sg-guest-mark">食</span><h2>登录后查看你的个人主页</h2><p>收藏店铺、发布笔记，并参与社区讨论。</p><button class="sg-primary-btn" type="button" @click="openAuth('login')">去登录</button></section>
          <div class="sg-profile-grid"><section class="sg-panel"><div class="sg-section-title compact"><div><span class="sg-kicker">SAVED PLACES</span><h2>我的收藏</h2></div><span class="sg-count">{{ favoriteShops.length }} 家</span></div><p v-if="!favoriteShops.length" class="sg-empty">还没有收藏店铺。</p><div v-else class="sg-saved-list"><button v-for="shop in favoriteShops" :key="shop.id" class="sg-saved-item" type="button" @click="openShop(shop)"><img :src="shopImage(shop)" :alt="shop.name" /><span><strong>{{ shop.name }}</strong><small>{{ shop.category || shop.type || '店铺' }}</small><em>{{ shop.address || '附近店铺' }}</em></span><i class="fa-solid fa-arrow-up-right-from-square"></i></button></div></section><section class="sg-panel sg-side-panel"><i class="fa-solid fa-map-location-dot"></i><h2>继续发现附近好店</h2><p>回到推荐页，探索食品店和饮品店，把下一次出发交给好味道。</p><button class="sg-outline-btn" type="button" @click="selectTab('recommend')">去发现 <i class="fa-solid fa-arrow-right"></i></button></section></div>
        </section>
      </template>
    </main>

    <nav class="sg-mobile-nav" aria-label="移动端主导航">
      <button :class="{ active: activeTab === 'recommend' }" type="button" @click="selectTab('recommend')"><i class="fa-solid fa-compass"></i><span>发现</span></button>
      <button :class="{ active: activeTab === 'community' }" type="button" @click="selectTab('community')"><i class="fa-solid fa-book-open"></i><span>社区</span></button>
      <button :class="{ active: activeTab === 'profile' }" type="button" @click="selectTab('profile')"><i class="fa-solid fa-user"></i><span>我的</span></button>
    </nav>

    <div v-if="selectedItem" class="sg-modal-backdrop" @click.self="selectedItem = null">
      <section class="sg-modal sg-item-modal"><button class="sg-modal-close" type="button" @click="selectedItem = null"><i class="fa-solid fa-xmark"></i></button><span class="sg-menu-icon large">{{ selectedItem.type === 'drink' ? '饮' : '食' }}</span><span class="sg-kicker">MENU ITEM</span><h2>{{ selectedItem.name }}</h2><p>{{ selectedItem.introduction || '暂无介绍' }}</p><div class="sg-item-meta"><span>{{ selectedItem.type === 'drink' ? '饮品' : '食物' }}</span><span>{{ selectedItem.status === 1 ? '在售' : '暂停售卖' }}</span></div><div v-if="itemNotes.length" class="sg-item-notes"><strong>相关笔记</strong><button v-for="note in itemNotes" :key="note.id" type="button" @click="selectedItem = null; openNote(note)">{{ note.title }}</button></div></section>
    </div>

    <div v-if="authOpen" class="sg-modal-backdrop" @click.self="closeAuth">
      <section class="sg-modal"><button class="sg-modal-close" type="button" @click="closeAuth"><i class="fa-solid fa-xmark"></i></button><span class="sg-modal-mark">食</span><span class="sg-kicker centered">{{ authMode === 'login' ? 'WELCOME BACK' : 'JOIN THE COMMUNITY' }}</span><h2>{{ authMode === 'login' ? '欢迎回来' : '加入拾光美食' }}</h2><p class="sg-modal-subtitle">{{ authMode === 'login' ? '登录后收藏店铺，参与美食讨论。' : '创建账号，记录你的味觉地图。' }}</p><form @submit.prevent="submitAuth"><template v-if="authMode === 'login'"><label>账号或手机号<input v-model="authForm.identifier" autocomplete="username" placeholder="请输入账号或手机号" /></label></template><template v-else><label>昵称<input v-model="authForm.nickname" autocomplete="name" placeholder="至少 2 个字符" /></label><label>账号<input v-model="authForm.account" autocomplete="username" placeholder="4-32 位字母、数字或下划线" /></label><label>手机号<input v-model="authForm.phone" autocomplete="tel" placeholder="请输入手机号" /></label></template><label>密码<input v-model="authForm.password" type="password" autocomplete="current-password" placeholder="至少 8 位" /></label><label v-if="authMode === 'register'">确认密码<input v-model="authForm.confirmPassword" type="password" autocomplete="new-password" placeholder="再次输入密码" /></label><button class="sg-primary-btn wide" type="submit" :disabled="authLoading">{{ authLoading ? '提交中...' : authMode === 'login' ? '登录' : '注册' }}</button></form><button class="sg-switch-btn" type="button" @click="switchAuth">{{ authMode === 'login' ? '还没有账号？去注册' : '已有账号？去登录' }}</button></section>
    </div>

    <div v-if="aiOpen" class="sg-modal-backdrop" @click.self="closeAiAssistant">
      <section class="sg-modal sg-ai-modal">
        <button class="sg-modal-close" type="button" aria-label="关闭 AI 助手" @click="closeAiAssistant"><i class="fa-solid fa-xmark"></i></button>
        <span class="sg-modal-mark"><i class="fa-solid fa-wand-magic-sparkles"></i></span>
        <span class="sg-kicker centered">AI FOOD GUIDE</span>
        <h2>问问 AI 助手</h2>
        <p class="sg-modal-subtitle">查询平台中的店铺、美食、饮品和菜单信息。当前窗口是一个独立会话。</p>
        <div v-if="aiSessionLoading" class="sg-ai-session-loading"><i class="fa-solid fa-circle-notch fa-spin"></i>正在创建新会话...</div>
        <div v-else-if="!aiMessages.length" class="sg-ai-empty"><i class="fa-regular fa-comments"></i><p>你好，我可以帮你查找店铺、菜品和饮品信息。</p><small>你可以连续提问，我会记住当前会话中的内容。</small></div>
        <div v-else class="sg-ai-messages" aria-live="polite">
          <div v-for="(message, index) in aiMessages" :key="`${message.role}-${index}`" :class="['sg-ai-message', `is-${message.role}`]">
            <span class="sg-ai-message-avatar"><i :class="message.role === 'user' ? 'fa-solid fa-user' : 'fa-solid fa-sparkles'"></i></span>
            <div class="sg-ai-message-content"><span class="sg-ai-message-role">{{ message.role === 'user' ? '你' : 'AI 助手' }}</span><p>{{ message.content }}</p></div>
          </div>
          <div v-if="aiLoading" class="sg-ai-message is-assistant"><span class="sg-ai-message-avatar"><i class="fa-solid fa-sparkles"></i></span><div class="sg-ai-message-content"><span class="sg-ai-message-role">AI 助手</span><p class="sg-ai-typing"><i class="fa-solid fa-circle-notch fa-spin"></i>正在思考...</p></div></div>
        </div>
        <form @submit.prevent="submitAiQuery">
          <label>你的问题<textarea v-model="aiQuestion" rows="3" maxlength="4000" autofocus :disabled="aiSessionLoading" placeholder="例如：附近有什么适合两个人聊天的咖啡店？"></textarea></label>
          <div class="sg-ai-form-meta"><span>{{ aiQuestion.length }}/4000</span><span v-if="aiModel">模型：{{ aiModel }}</span></div>
          <button class="sg-primary-btn wide" type="submit" :disabled="aiLoading || aiSessionLoading || !aiConversationId"><i v-if="!aiLoading" class="fa-solid fa-paper-plane"></i><i v-else class="fa-solid fa-circle-notch fa-spin"></i>{{ aiLoading ? '正在查询...' : '发送问题' }}</button>
        </form>
      </section>
    </div>

    <div v-if="composerOpen" class="sg-modal-backdrop" @click.self="closeComposer">
      <section class="sg-modal sg-composer"><button class="sg-modal-close" type="button" @click="closeComposer"><i class="fa-solid fa-xmark"></i></button><span class="sg-modal-mark"><i class="fa-solid fa-pen"></i></span><span class="sg-kicker">SHARE A NOTE</span><h2>发布一篇笔记</h2><p class="sg-modal-subtitle">分享你对美食和饮品的真实体验。</p><form @submit.prevent="submitNote"><label>笔记标题<input v-model="noteDraft.title" maxlength="80" placeholder="例如：这家店的招牌拿铁值得专程来喝" /></label><div class="sg-form-row"><label>店铺名<input v-model="noteDraft.shop" maxlength="80" placeholder="店铺名（可选）" /></label><label>美食或饮品名称<input v-model="noteDraft.itemName" maxlength="64" placeholder="例如：招牌拿铁" /></label></div><label>类型<select v-model="noteDraft.itemType"><option value="food">食物</option><option value="drink">饮品</option></select></label><label>笔记内容<textarea v-model="noteDraft.content" rows="5" maxlength="5000" placeholder="写下你的口味感受、推荐理由或避坑心得..."></textarea></label><div class="sg-upload-row"><span>{{ noteDraft.content.length }}/5000 · {{ noteDraft.images.length }}/9 张照片</span><button class="sg-outline-btn" type="button" @click="fileInput?.click()"><i class="fa-solid fa-image"></i> 添加照片</button><input ref="fileInput" hidden type="file" accept="image/*" multiple @change="handleImageChange" /></div><div v-if="noteDraft.images.length" class="sg-preview-list"><div v-for="(image, index) in noteDraft.images" :key="index"><img :src="image" alt="待发布照片" /><button type="button" @click="removeDraftImage(index)"><i class="fa-solid fa-xmark"></i></button></div></div><button class="sg-primary-btn wide" type="submit" :disabled="composerLoading">{{ composerLoading ? '发布中...' : '发布笔记' }}</button></form></section>
    </div>

    <div v-if="commentsOpen" class="sg-modal-backdrop" @click.self="closeComments">
      <section class="sg-modal sg-comments-modal"><button class="sg-modal-close" type="button" @click="closeComments"><i class="fa-solid fa-xmark"></i></button><span class="sg-modal-mark"><i class="fa-regular fa-comment"></i></span><span class="sg-kicker">DISCUSSION</span><h2>笔记评论</h2><p class="sg-modal-subtitle">{{ selectedNote?.title }}</p><div v-if="loadingComments" class="sg-empty">正在加载评论...</div><div v-else-if="!comments.length" class="sg-empty">暂无评论，来说点什么吧。</div><div v-else class="sg-comment-list modal-list"><div v-for="comment in comments" :key="comment.id" class="sg-comment"><img :src="avatarUrl(comment, comment.authorName)" alt="" /><div class="sg-comment-content"><div class="sg-comment-heading"><strong>{{ comment.authorName || `用户${comment.userId}` }}</strong><button v-if="canDeleteComment(comment, selectedNote)" type="button" @click="deleteComment(comment, selectedNote)"><i class="fa-regular fa-trash-can"></i></button></div><small>{{ comment.publishedAt ? formatDate(comment.publishedAt) : '刚刚' }}</small><p>{{ comment.content }}</p></div></div></div><textarea v-model="commentText" rows="3" maxlength="2000" placeholder="写下你的评论..."></textarea><button class="sg-primary-btn wide" type="button" :disabled="commentLoading" @click="submitComment">{{ commentLoading ? '发送中...' : '发表评论' }}</button></section>
    </div>

    <div v-if="menuOpen" class="sg-modal-backdrop" @click.self="menuOpen = false">
      <section class="sg-modal"><button class="sg-modal-close" type="button" @click="menuOpen = false"><i class="fa-solid fa-xmark"></i></button><span class="sg-modal-mark"><i class="fa-solid fa-utensils"></i></span><span class="sg-kicker">ADD TO MENU</span><h2>补充店内菜单</h2><p class="sg-modal-subtitle">把你知道的菜品或饮品分享给下一位食客。</p><form @submit.prevent="submitMenuItem"><label>名称<input v-model="menuDraft.name" placeholder="例如：桂花拿铁" /></label><label>类型<select v-model="menuDraft.type"><option value="food">食物</option><option value="drink">饮品</option></select></label><label>介绍<textarea v-model="menuDraft.introduction" rows="4" placeholder="简单介绍一下口味或特色（可选）"></textarea></label><button class="sg-primary-btn wide" type="submit" :disabled="menuLoading">{{ menuLoading ? '保存中...' : '补充菜单' }}</button></form></section>
    </div>

    <transition name="sg-toast"><div v-if="toast" class="sg-toast"><i class="fa-solid fa-circle-check"></i>{{ toast }}</div></transition>
    <button class="sg-top-button" type="button" aria-label="回到顶部" @click="scrollToTop"><i class="fa-solid fa-arrow-up"></i></button>
  </div>
</template>
