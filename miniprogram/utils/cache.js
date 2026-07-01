/**
 * 本地缓存管理工具
 * 封装微信本地存储，支持过期时间
 */

const CACHE_PREFIX = 'hmdp_'
const DEFAULT_EXPIRE = 30 * 60 * 1000 // 默认30分钟过期

/**
 * 设置缓存（支持过期）
 * @param {string} key 缓存键
 * @param {*} value 缓存值
 * @param {number} [expire=DEFAULT_EXPIRE] 过期时间(ms)，0表示永不过期
 */
function setCache(key, value, expire = DEFAULT_EXPIRE) {
  const cacheKey = CACHE_PREFIX + key
  const item = {
    data: value,
    expire: expire > 0 ? Date.now() + expire : 0
  }
  try {
    wx.setStorageSync(cacheKey, JSON.stringify(item))
  } catch (e) {
    console.warn('缓存写入失败:', key, e)
  }
}

/**
 * 获取缓存（自动判断是否过期）
 * @param {string} key 缓存键
 * @returns {*} 缓存值，过期返回null
 */
function getCache(key) {
  const cacheKey = CACHE_PREFIX + key
  try {
    const str = wx.getStorageSync(cacheKey)
    if (!str) return null

    const item = JSON.parse(str)

    // 判断是否过期
    if (item.expire > 0 && Date.now() > item.expire) {
      wx.removeStorageSync(cacheKey)
      return null
    }

    return item.data
  } catch (e) {
    return null
  }
}

/**
 * 删除缓存
 */
function removeCache(key) {
  wx.removeStorageSync(CACHE_PREFIX + key)
}

/**
 * 清除所有应用缓存
 */
function clearCache() {
  try {
    const info = wx.getStorageInfoSync()
    info.keys.forEach(k => {
      if (k.startsWith(CACHE_PREFIX)) {
        wx.removeStorageSync(k)
      }
    })
  } catch (e) {
    console.warn('清除缓存失败:', e)
  }
}

module.exports = { setCache, getCache, removeCache, clearCache }
