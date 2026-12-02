<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { loadAmap } from '../amapLoader'

const props = defineProps({
  shop: { type: Object, required: true },
  currentLocation: { type: Object, default: null },
  apiKey: { type: String, default: '' },
  securityJsCode: { type: String, default: '' },
})

const mapElement = ref(null)
const expanded = ref(false)
const loading = ref(true)
const error = ref('')
let mapInstance = null
let amap = null
let shopMarkers = []
let userMarker = null

function numberOrNull(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

function pointFrom(value) {
  const longitude = numberOrNull(value?.longitude)
  const latitude = numberOrNull(value?.latitude)
  return longitude == null || latitude == null ? null : { longitude, latitude }
}

function selectedShopPoint() {
  return pointFrom({ longitude: props.shop?.longitude, latitude: props.shop?.latitude })
}

function currentPoint() {
  return pointFrom(props.currentLocation)
}

function markerContent(kind) {
  if (kind === 'user') {
    return '<span class="sg-amap-user-pin"><i class="fa-solid fa-location-crosshairs"></i></span>'
  }
  return '<span class="sg-amap-shop-pin"><i class="fa-solid fa-utensils"></i></span>'
}

function clearMarkers() {
  if (!mapInstance) return
  if (userMarker) mapInstance.remove(userMarker)
  if (shopMarkers.length) mapInstance.remove(shopMarkers)
  userMarker = null
  shopMarkers = []
}

function addMarker(point, kind, title) {
  const marker = new amap.Marker({
    position: [point.longitude, point.latitude],
    title,
    content: markerContent(kind),
    offset: new amap.Pixel(-15, -15),
    zIndex: kind === 'user' ? 120 : 100,
  })
  marker.setMap(mapInstance)
  return marker
}

function createShopMarker(point) {
  shopMarkers = [addMarker(point, 'shop', props.shop?.name || '当前店铺')]
}

function fitMap(points) {
  const validPoints = points.filter(Boolean).map((point) => [point.longitude, point.latitude])
  if (!validPoints.length) return
  if (validPoints.length === 1) {
    mapInstance.setCenter(validPoints[0])
    mapInstance.setZoom(15)
    return
  }
  mapInstance.setFitView(null, false, [38, 38, 38, 38])
}

async function loadMap() {
  loading.value = true
  error.value = ''
  try {
    const userPoint = currentPoint()
    if (!userPoint) throw new Error('暂时没有获取到当前位置，请先允许浏览器定位')
    const selectedPoint = selectedShopPoint()
    if (!selectedPoint) throw new Error('当前店铺暂无有效位置')

    amap = await loadAmap({
      apiKey: props.apiKey,
      securityJsCode: props.securityJsCode,
      plugins: [],
    })

    await nextTick()
    if (!mapInstance) {
      mapInstance = new amap.Map(mapElement.value, {
        zoom: 14,
        center: [userPoint.longitude, userPoint.latitude],
        resizeEnable: true,
        zooms: [3, 20],
      })
    }
    clearMarkers()
    userMarker = addMarker(userPoint, 'user', '我的位置')
    createShopMarker(selectedPoint)
    fitMap([userPoint, selectedPoint])
  } catch (mapError) {
    error.value = mapError?.message || '地图加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function toggleExpanded() {
  expanded.value = !expanded.value
  if (expanded.value) {
    await nextTick()
    window.setTimeout(() => {
      mapInstance?.resize()
      if (mapInstance) mapInstance.setFitView(null, false, [54, 54, 54, 54])
    }, 80)
  }
}

function closeExpanded() {
  expanded.value = false
  nextTick(() => mapInstance?.resize())
}

function handleEscape(event) {
  if (event.key === 'Escape' && expanded.value) closeExpanded()
}

watch(
  () => [props.shop?.id, props.currentLocation?.longitude, props.currentLocation?.latitude],
  () => {
    if (mapElement.value) loadMap()
  },
)

onMounted(() => {
  window.addEventListener('keydown', handleEscape)
  loadMap()
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleEscape)
  mapInstance?.destroy()
  mapInstance = null
})
</script>

<template>
  <section class="sg-map-tool" :class="{ 'is-expanded': expanded }">
    <div class="sg-map-tool-heading">
      <div>
        <span class="sg-kicker">LOCATION</span>
        <h2>位置地图</h2>
      </div>
      <button v-if="expanded" class="sg-map-close" type="button" aria-label="关闭地图" @click="closeExpanded">
        <i class="fa-solid fa-xmark"></i>
      </button>
      <button v-else class="sg-map-expand" type="button" aria-label="放大地图" @click="toggleExpanded">
        <i class="fa-solid fa-expand"></i>
      </button>
    </div>

    <div ref="mapElement" class="sg-map-canvas" :aria-label="expanded ? '店铺位置大地图' : '店铺位置小地图'">
      <div v-if="loading" class="sg-map-state">
        <i class="fa-solid fa-spinner fa-spin"></i>
        <span>正在加载地图...</span>
      </div>
      <div v-else-if="error" class="sg-map-state is-error">
        <i class="fa-solid fa-location-dot"></i>
        <span>{{ error }}</span>
        <button type="button" @click="loadMap">重试</button>
      </div>
      <button v-if="!expanded && !loading && !error" class="sg-map-tap-layer" type="button" aria-label="点击放大地图" @click="toggleExpanded"></button>
    </div>

    <div class="sg-map-legend">
      <span><i class="sg-map-legend-dot user"></i>我的位置</span>
      <span><i class="sg-map-legend-dot shop"></i>当前店铺</span>
      <span class="sg-map-hint">点击地图放大查看</span>
    </div>
  </section>
</template>
