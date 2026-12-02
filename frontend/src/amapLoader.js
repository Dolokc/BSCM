let amapLoaderPromise

export function loadAmap({ apiKey, securityJsCode = '', plugins = [] } = {}) {
  if (!apiKey) {
    return Promise.reject(new Error('未配置前端高德 JavaScript API Key'))
  }
  if (window.AMap) return Promise.resolve(window.AMap)
  if (amapLoaderPromise) return amapLoaderPromise

  if (securityJsCode) {
    window._AMapSecurityConfig = { securityJsCode }
  }

  const pluginParam = plugins.length ? `&plugin=${encodeURIComponent(plugins.join(','))}` : ''
  amapLoaderPromise = new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(apiKey)}${pluginParam}`
    script.async = true
    script.onload = () =>
      window.AMap ? resolve(window.AMap) : reject(new Error('高德地图脚本加载失败'))
    script.onerror = () => reject(new Error('无法加载高德地图脚本，请检查网络或 Key 配置'))
    document.head.append(script)
  })
  return amapLoaderPromise
}
