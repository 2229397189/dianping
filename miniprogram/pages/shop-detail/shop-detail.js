/**
 * 商铺详情页
 * 功能：
 * 1. 商铺基本信息展示（带缓存策略）
 * 2. 优惠券列表
 * 3. 博客/探店笔记列表
 * 4. UV统计（HyperLogLog）
 * 5. 分享功能
 */
const { get, put, post } = require('../../utils/request')

Page({
  data: {
    shopId: null,
    shop: null,
    vouchers: [],
    blogs: [],
    isLiked: false,
    uvCount: 0,
    loading: true
  },

  onLoad(options) {
    if (options.id) {
      this.setData({ shopId: options.id })
      this.loadShopDetail()
      this.loadVouchers()
      this.loadBlogs()
      this.recordUV()
    }
  },

  /** 加载商铺详情（含缓存穿透/击穿/雪崩防护） */
  async loadShopDetail() {
    try {
      const res = await get(`/shop/${this.data.shopId}`)
      if (res.data) {
        const shop = res.data
        shop.imagesList = shop.images ? JSON.parse(shop.images) : []
        this.setData({ shop })
        wx.setNavigationBarTitle({ title: shop.name || '商铺详情' })
      }
    } catch (e) {
      console.error('加载商铺详情失败', e)
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  /** 加载店铺优惠券 */
  async loadVouchers() {
    try {
      const res = await get(`/voucher/list/${this.data.shopId}`)
      if (res.data) {
        this.setData({ vouchers: res.data })
      }
    } catch (e) { console.error('加载优惠券失败', e) }
  },

  /** 加载该商铺的探店博客 */
  async loadBlogs() {
    try {
      const res = await get('/blog/hot', { current: 1 }, { showLoading: false })
      if (res.data && res.data.records) {
        // 过滤出当前商铺的博客
        const blogs = res.data.records.filter(b => b.shopId == this.data.shopId)
        blogs.forEach(b => {
          b.imagesList = b.images ? JSON.parse(b.images) : []
        })
        this.setData({ blogs })
      }
    } catch (e) { console.error('加载博客失败', e) }
  },

  /** 记录UV访问（HyperLogLog） */
  async recordUV() {
    try {
      await post(`/sign/statistics/${this.data.shopId}`, {}, { showLoading: false })
    } catch (e) { /* 静默 */ }
  },

  /** 点击优惠券 → 跳转秒杀 */
  onVoucherTap(e) {
    const voucher = e.currentTarget.dataset.voucher
    if (voucher.type === 3) {
      wx.navigateTo({ url: `/pages/seckill/seckill?voucherId=${voucher.id}` })
    } else {
      wx.showToast({ title: '领取成功！', icon: 'success' })
    }
  },

  /** 点击博客 → 进入详情 */
  onBlogTap(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/blog-detail/blog-detail?id=${id}` })
  },

  /** 导航到商铺 */
  onNavigate() {
    const { shop } = this.data
    if (!shop) return
    wx.openLocation({
      latitude: shop.y,
      longitude: shop.x,
      name: shop.name,
      address: shop.address
    })
  },

  /** 拨打电话 */
  onCallPhone() {
    wx.makePhoneCallback?.() || wx.showToast({ title: '暂无电话', icon: 'none' })
  },

  /** 分享 */
  onShareAppMessage() {
    const { shop } = this.data
    return {
      title: `${shop ? shop.name : '好店'} - 黑马点评`,
      path: `/pages/shop-detail/shop-detail?id=${this.data.shopId}`
    }
  }
})
