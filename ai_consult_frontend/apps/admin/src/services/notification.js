class NotificationService {
  constructor() {
    this.audioContext = null
    this.permission = Notification.permission
    this.enabled = localStorage.getItem('notification_enabled') !== 'false'
  }

  async requestPermission() {
    if (!('Notification' in window)) {
      console.warn('浏览器不支持通知功能')
      return false
    }

    if (Notification.permission === 'granted') {
      this.permission = 'granted'
      return true
    }

    if (Notification.permission !== 'denied') {
      const permission = await Notification.requestPermission()
      this.permission = permission
      return permission === 'granted'
    }

    return false
  }

  setEnabled(enabled) {
    this.enabled = enabled
    localStorage.setItem('notification_enabled', enabled.toString())
  }

  isEnabled() {
    return this.enabled && this.permission === 'granted'
  }

  async playSound() {
    try {
      if (!this.audioContext) {
        this.audioContext = new (window.AudioContext || window.webkitAudioContext)()
      }

      const oscillator = this.audioContext.createOscillator()
      const gainNode = this.audioContext.createGain()

      oscillator.connect(gainNode)
      gainNode.connect(this.audioContext.destination)

      oscillator.frequency.setValueAtTime(800, this.audioContext.currentTime)
      oscillator.frequency.setValueAtTime(600, this.audioContext.currentTime + 0.1)
      oscillator.frequency.setValueAtTime(800, this.audioContext.currentTime + 0.2)

      gainNode.gain.setValueAtTime(0.3, this.audioContext.currentTime)
      gainNode.gain.exponentialRampToValueAtTime(0.01, this.audioContext.currentTime + 0.5)

      oscillator.start(this.audioContext.currentTime)
      oscillator.stop(this.audioContext.currentTime + 0.5)
    } catch (e) {
      console.warn('播放提示音失败:', e)
    }
  }

  async show(title, options = {}) {
    if (!this.isEnabled()) {
      await this.requestPermission()
      if (!this.isEnabled()) return null
    }

    const defaultOptions = {
      icon: '/favicon.ico',
      badge: '/favicon.ico',
      requireInteraction: true,
      ...options
    }

    const notification = new Notification(title, defaultOptions)

    if (options.onClick) {
      notification.onclick = options.onClick
    }

    this.playSound()

    return notification
  }

  notifyNewRequest(userId, reason) {
    return this.show('新的客服请求', {
      body: `用户 ${userId}: ${reason || '请求人工客服'}`,
      tag: 'new-request',
      onClick: () => {
        window.focus()
        window.location.href = '/customer-service'
      }
    })
  }

  notifyNewMessage(sender, content) {
    return this.show('新消息', {
      body: `${sender}: ${content}`,
      tag: 'new-message',
      onClick: () => {
        window.focus()
      }
    })
  }
}

export const notificationService = new NotificationService()
