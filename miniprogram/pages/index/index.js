/**
 * 首页 - 附近商铺（GEO定位查询）
 * 功能：
 * 1. 基于用户当前位置GEO查询附近商铺
 * 2. 按类型筛选商铺
 * 3. 下拉刷新 + 上拉加载更多
 * 4. 商铺卡片展示（图片/名称/评分/距离）
 */
const { get } = require('../../utils/request')
const { setCache, getCache } = require('../../utils/cache')

Page({
  data: {
    // 店铺类型列表
    shopTypes: [],
    currentTypeIndex: 0,
    // 商铺列表
    shopList: [],
    // 分页
    current: 1,
    loading: false,
    noMore: false,
    // 用户位置
    location: { x: 116.397, y: 39.916 }
  },

  onLoad() {
    this.getLocation()
    this.loadShopTypes()
    this.loadShops(true)
  },

  onShow() {
    // 每次显示时刷新位置
    this.getLocation()
  },

  /**
   * 获取用户当前位置
   */
  getLocation() {
    const app = getApp()
    if (app.globalData.location.x !== 0) {
      this.setData({ location: app.globalData.location })
      return
    }
    wx.getLocation({
      type: 'gcj02',
      success: (res) => {
        const loc = { x: res.longitude, y: res.latitude }
        this.setData({ location: loc })
        app.globalData.location = loc
        // 获取到位置后重新加载商铺
        this.setData({ current: 1, shopList: [], noMore: false })
        this.loadShops(true)
      },
      fail: () => {
        console.warn('获取位置失败，使用默认坐标(北京)')
      }
    })
  },

  /**
   * 加载店铺类型
   */
  async loadShopTypes() {
    try {
      const res = await get('/shop-type/list')
      if (res.data) {
        this.setData({ shopTypes: res.data })
      }
    } catch (e) { console.error('加载店铺类型失败', e) }
  },

  /**
   * 加载附近商铺列表（GEO查询）
   */
  async loadShops(isRefresh = false) {
    if (this.data.loading || this.data.noMore) return

    this.setData({ loading: true })

    if (isRefresh) {
      this.setData({ current: 1, noMore: false })
    }

    try {
      const { location, current, shopTypes, currentTypeIndex } = this.data
      const typeId = shopTypes.length > 0 ? shopTypes[currentTypeIndex].id : null

      // 使用GEO接口查询附近商铺
      const res = await get('/shop/nearby', {
        x: location.x,
        y: location.y
      }, { showLoading: false })

      let list = []
      if (res.data && Array.isArray(res.data)) {
        list = res.data.map(item => ({
          ...item,
          distanceStr: item.distance < 1000
            ? Math.round(item.distance) + 'm'
            : (item.distance / 1000).toFixed(1) + 'km'
        }))
      }

      // 如果GEO没有数据，回退到普通分页查询
      if (list.length === 0) {
        const fallbackRes = await get('/shop/of/type', {
          typeId: typeId,
          current: isRefresh ? 1 : current,
          x: location.x,
          y: location.y
        }, { showLoading: false })

        if (fallbackRes.data && fallbackRes.data.records) {
          list = fallbackRes.data.records.map(s => ({
            ...s,
            images: s.images ? JSON.parse(s.images) : [],
            distanceStr: '--'
          }))
        }
      }

      if (isRefresh) {
        this.setData({ shopList: list, current: 1 })
      } else {
        this.setData({ shopList: [...this.data.shopList, ...list], current: current + 1 })
      }

      // 判断是否还有更多
      if (!res.data || res.data.length === 0 || list.length < 10) {
        this.setData({ noMore: true })
      }

      // 缓存首页数据
      setCache('index_shops', this.data.shopList)
    } catch (e) {
      console.error('加载商铺失败', e)
      // 尝试从缓存恢复
      const cached = getCache('index_shops')
      if (cached && this.data.shopList.length === 0) {
        this.setData({ shopList: cached })
      }
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  /**
   * 切换店铺类型
   */
  onTypeTap(e) {
    const index = e.currentTarget.dataset.index
    this.setData({ currentTypeIndex: index, current: 1, shopList: [], noMore: false })
    this.loadShops(true)
  },

  /**
   * 点击商铺卡片 → 进入详情页
   */
  onShopTap(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/shop-detail/shop-detail?id=${id}` })
  },

  /** 下拉刷新 */
  onPullDownRefresh() {
    this.loadShops(true)
  },

  /** 上拉加载更多 */
  onReachBottom() {
    this.loadShops(false)
  },

  /**
   * 分享功能
   */
  onShareAppMessage() {
    return {
      title: '黑马点评 - 发现身边好店',
      path: '/pages/index/index'
    }
  }
})
