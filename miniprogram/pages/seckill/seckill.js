/**
 * 秒杀优惠券页面（优惠券秒杀模块）
 * 功能：
 * 1. 秒杀优惠券列表（含倒计时）
 * 2. Lua脚本原子性下单（防超卖 + 一人一单）
 * 3. 分布式锁保护
 * 4. 库存实时显示
 * 5. 订单状态查询
 */
const { get, post } = require('../../utils/request')
const app = getApp()

Page({
  data: {
    voucherList: [],
    countdownMap: {},
    timer: null,
    seckilling: false,
    currentVoucherId: null
  },

  onLoad(options) {
    if (options.voucherId) {
      this.setData({ currentVoucherId: options.voucherId })
    }
    this.loadSeckillVouchers()
    this.startCountdownTimer()
  },

  onUnload() {
    if (this.data.timer) clearInterval(this.data.timer)
  },

  onShow() {
    this.startCountdownTimer()
  },

  onHide() {
    if (this.data.timer) clearInterval(this.data.timer)
  },

  /** 加载秒杀优惠券列表 */
  async loadSeckillVouchers() {
    try {
      // 获取所有优惠券，筛选出秒杀券(type=3)
      const res = await get('/voucher/list/1', {}, { showLoading: false })
      let vouchers = []
      if (res.data) {
        vouchers = res.data.filter(v => v.type === 3).map(v => ({
          ...v,
          statusText: this.getSeckillStatus(v.beginTime, v.endTime),
          remainingTime: this.calcRemaining(v.endTime)
        }))
      }
      this.setData({ voucherList: vouchers })
    } catch (e) {
      console.error('加载秒杀券失败', e)
    }
  },

  /** 启动倒计时定时器 */
  startCountdownTimer() {
    if (this.data.timer) clearInterval(this.data.timer)
    this.data.timer = setInterval(() => {
      this.updateCountdowns()
    }, 1000)
  },

  /** 更新所有券的倒计时 */
  updateCountdowns() {
    const { voucherList } = this.data
    if (!voucherList || voucherList.length === 0) return

    const countdownMap = {}
    voucherList.forEach(v => {
      countdownMap[v.id] = this.formatCountdown(this.calcRemaining(v.endTime))
    })
    this.setData({ countdownMap })
  },

  /** 执行秒杀下单（Lua脚本原子性操作） */
  async onSeckill(e) {
    const voucherId = e.currentTarget.dataset.id

    // 检查登录
    if (!app.globalData.token) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      setTimeout(() => wx.navigateTo({ url: '/pages/login/login' }), 1500)
      return
    }

    if (this.data.seckilling) return
    this.setData({ seckilling: true })

    try {
      wx.showLoading({ title: '抢购中...', mask: true })

      // 调用秒杀接口（后端Lua脚本保证：判断库存→扣库存→一人一单）
      const res = await post(`/voucher/seckill/${voucherId}`)

      if (res.success !== false && res.data) {
        wx.hideLoading()
        wx.showModal({
          title: '🎉 抢购成功！',
          content: `订单号：${res.data}\n请在"我的-我的订单"中查看`,
          confirmText: '查看订单',
          success(modalRes) {
            if (modalRes.confirm) {
              wx.switchTab({ url: '/pages/profile/profile' })
            }
          }
        })
        // 刷新列表
        this.loadSeckillVouchers()
      }
    } catch (err) {
      wx.hideLoading()
      // 错误已在request工具中Toast提示
    } finally {
      this.setData({ seckilling: false })
    }
  },

  /** 格式化倒计时 */
  formatCountdown(ms) {
    if (ms <= 0) return '已结束'

    const totalSeconds = Math.floor(ms / 1000)
    const hours = Math.floor(totalSeconds / 3600)
    const minutes = Math.floor((totalSeconds % 3600) / 60)
    const seconds = totalSeconds % 60

    if (hours > 0) {
      return `${String(hours).padStart(2,'0')}:${String(minutes).padStart(2,'0')}:${String(seconds).padStart(2,'0')}`
    }
    return `${String(minutes).padStart(2,'0')}:${String(seconds).padStart(2,'0')}`
  },

  /** 计算剩余时间(ms） */
  calcRemaining(endTime) {
    if (!endTime) return 0
    const end = new Date(endTime).getTime()
    return end - Date.now()
  },

  /** 获取秒杀状态文本 */
  getSeckillStatus(beginTime, endTime) {
    const now = Date.now()
    const begin = new Date(beginTime).getTime()
    const end = new Date(endTime).getTime()

    if (now < begin) return '即将开始'
    if (now > end) return '已结束'
    return '进行中'
  },

  /** 分享 */
  onShareAppMessage() {
    return { title: '限时秒杀！手慢无~', path: '/pages/seckill/seckill' }
  }
})
