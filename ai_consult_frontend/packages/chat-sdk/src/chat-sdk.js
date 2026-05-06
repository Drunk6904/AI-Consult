(function(global) {
  'use strict';

  var AIChatSDK = function(options) {
    this.options = Object.assign({
      apiEndpoint: '/api/v1',
      position: 'bottom-right',
      primaryColor: '#6366f1',
      secondaryColor: '#8b5cf6',
      title: 'AI 智能客服',
      subtitle: '在线',
      welcomeMessage: '您好！我是智能客服助手，有什么可以帮助您的吗？',
      placeholder: '请输入您的问题...',
      showPoweredBy: true,
      autoOpen: false,
      persistConversation: true,
      onOpen: null,
      onClose: null,
      onMessage: null,
      onError: null
    }, options);

    this.isOpen = false;
    this.messages = [];
    this.sessionId = null;
    this.userId = this.generateUserId();
    this.container = null;
    this.trigger = null;
    this.window = null;
    this.messagesContainer = null;
    this.input = null;
    this.sendBtn = null;
    this.badge = null;
    this.unreadCount = 0;
    this.isTyping = false;
    this.sessionMode = 'ai';
    this.currentRecordId = null;
    this.wsConnected = false;

    this.init();
  };

  AIChatSDK.prototype = {
    init: function() {
      this.loadStyles();
      this.createContainer();
      this.createTrigger();
      this.createWindow();
      this.loadPersistedData();
      this.bindEvents();

      if (this.options.autoOpen) {
        this.open();
      }
    },

    loadStyles: function() {
      if (document.getElementById('ai-chat-sdk-styles')) return;

      var style = document.createElement('style');
      style.id = 'ai-chat-sdk-styles';
      style.textContent = this.getStyles();
      document.head.appendChild(style);
    },

    getStyles: function() {
      return '@import url("https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap");:root{--ai-chat-primary:' + this.options.primaryColor + ';--ai-chat-primary-dark:' + this.adjustColor(this.options.primaryColor, -20) + ';--ai-chat-secondary:' + this.options.secondaryColor + ';--ai-chat-success:#10b981;--ai-chat-warning:#f59e0b;--ai-chat-danger:#ef4444;--ai-chat-bg:#fff;--ai-chat-bg-secondary:#f8fafc;--ai-chat-text:#1e293b;--ai-chat-text-secondary:#64748b;--ai-chat-border:#e2e8f0;--ai-chat-shadow:0 20px 60px -10px rgba(0,0,0,.2);--ai-chat-radius:20px;--ai-chat-transition:all .3s cubic-bezier(.4,0,.2,1)}.ai-chat-sdk *{margin:0;padding:0;box-sizing:border-box}.ai-chat-sdk{font-family:Inter,-apple-system,BlinkMacSystemFont,Segoe UI,Roboto,sans-serif;position:fixed;z-index:9999;transition:var(--ai-chat-transition)}.ai-chat-sdk.position-bottom-right{bottom:24px;right:24px}.ai-chat-sdk.position-bottom-left{bottom:24px;left:24px}.ai-chat-sdk.position-top-right{top:24px;right:24px}.ai-chat-sdk.position-top-left{top:24px;left:24px}.ai-chat-trigger{width:64px;height:64px;border-radius:50%;background:linear-gradient(135deg,var(--ai-chat-primary) 0%,var(--ai-chat-secondary) 100%);border:none;cursor:pointer;display:flex;align-items:center;justify-content:center;box-shadow:0 8px 32px rgba(99,102,241,.4);transition:var(--ai-chat-transition);position:relative;overflow:hidden}.ai-chat-trigger:hover{transform:scale(1.1);box-shadow:0 12px 40px rgba(99,102,241,.5)}.ai-chat-trigger svg{width:28px;height:28px;fill:#fff;transition:var(--ai-chat-transition)}.ai-chat-trigger.active svg{transform:rotate(180deg)}.ai-chat-badge{position:absolute;top:-4px;right:-4px;min-width:22px;height:22px;background:var(--ai-chat-danger);color:#fff;font-size:12px;font-weight:600;border-radius:11px;display:flex;align-items:center;justify-content:center;padding:0 6px;animation:badge-pulse 2s infinite}@keyframes badge-pulse{0%,to{transform:scale(1)}50%{transform:scale(1.1)}}.ai-chat-window{position:absolute;bottom:80px;right:0;width:400px;height:600px;background:var(--ai-chat-bg);border-radius:var(--ai-chat-radius);box-shadow:var(--ai-chat-shadow);display:flex;flex-direction:column;overflow:hidden;opacity:0;visibility:hidden;transform:translateY(20px) scale(.95);transition:var(--ai-chat-transition)}.ai-chat-sdk.position-bottom-left .ai-chat-window,.ai-chat-sdk.position-top-left .ai-chat-window{right:auto;left:0}.ai-chat-sdk.position-top-right .ai-chat-window,.ai-chat-sdk.position-top-left .ai-chat-window{bottom:auto;top:80px;transform:translateY(-20px) scale(.95)}.ai-chat-window.open{opacity:1;visibility:visible;transform:translateY(0) scale(1)}.ai-chat-sdk.position-top-right .ai-chat-window.open,.ai-chat-sdk.position-top-left .ai-chat-window.open{transform:translateY(0) scale(1)}.ai-chat-header{padding:20px 24px;background:linear-gradient(135deg,var(--ai-chat-primary) 0%,var(--ai-chat-secondary) 100%);color:#fff;display:flex;align-items:center;justify-content:space-between;flex-shrink:0}.ai-chat-header-left{display:flex;align-items:center;gap:12px}.ai-chat-avatar{width:44px;height:44px;background:hsla(0,0%,100%,.2);border-radius:50%;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:16px}.ai-chat-header-info h3{font-size:16px;font-weight:600;margin-bottom:2px}.ai-chat-status{font-size:12px;opacity:.9;display:flex;align-items:center;gap:6px}.ai-chat-status-dot{width:8px;height:8px;background:var(--ai-chat-success);border-radius:50%;animation:status-pulse 2s infinite}@keyframes status-pulse{0%,to{opacity:1}50%{opacity:.5}}.ai-chat-header-actions{display:flex;gap:8px}.ai-chat-header-btn{width:36px;height:36px;background:hsla(0,0%,100%,.15);border:none;border-radius:10px;cursor:pointer;display:flex;align-items:center;justify-content:center;transition:var(--ai-chat-transition)}.ai-chat-header-btn:hover{background:hsla(0,0%,100%,.25)}.ai-chat-header-btn svg{width:18px;height:18px;fill:#fff}.ai-chat-messages{flex:1;overflow-y:auto;padding:20px;background:var(--ai-chat-bg-secondary);scroll-behavior:smooth}.ai-chat-messages::-webkit-scrollbar{width:6px}.ai-chat-messages::-webkit-scrollbar-track{background:transparent}.ai-chat-messages::-webkit-scrollbar-thumb{background:var(--ai-chat-border);border-radius:3px}.ai-chat-welcome{text-align:center;padding:60px 20px}.ai-chat-welcome-icon{width:80px;height:80px;margin:0 auto 20px;background:linear-gradient(135deg,var(--ai-chat-primary) 0%,var(--ai-chat-secondary) 100%);border-radius:50%;display:flex;align-items:center;justify-content:center}.ai-chat-welcome-icon svg{width:40px;height:40px;fill:#fff}.ai-chat-welcome h4{font-size:18px;color:var(--ai-chat-text);margin-bottom:8px}.ai-chat-welcome p{font-size:14px;color:var(--ai-chat-text-secondary)}.ai-chat-message{display:flex;gap:12px;margin-bottom:16px;animation:message-in .3s ease}@keyframes message-in{0%{opacity:0;transform:translateY(10px)}to{opacity:1;transform:translateY(0)}}.ai-chat-message.user{flex-direction:row-reverse}.ai-chat-message-avatar{width:36px;height:36px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:600;flex-shrink:0}.ai-chat-message.ai .ai-chat-message-avatar{background:linear-gradient(135deg,var(--ai-chat-primary) 0%,var(--ai-chat-secondary) 100%);color:#fff}.ai-chat-message.user .ai-chat-message-avatar{background:var(--ai-chat-text-secondary);color:#fff}.ai-chat-message.agent .ai-chat-message-avatar{background:linear-gradient(135deg,var(--ai-chat-success) 0%,#34d399 100%);color:#fff}.ai-chat-message-content{max-width:75%}.ai-chat-message-name{font-size:11px;color:var(--ai-chat-text-secondary);margin-bottom:4px}.ai-chat-message.user .ai-chat-message-name{text-align:right}.ai-chat-message-bubble{padding:14px 18px;border-radius:18px;font-size:14px;line-height:1.6;word-break:break-word}.ai-chat-message.ai .ai-chat-message-bubble{background:#fff;color:var(--ai-chat-text);border-bottom-left-radius:4px;box-shadow:0 2px 8px rgba(0,0,0,.05)}.ai-chat-message.user .ai-chat-message-bubble{background:linear-gradient(135deg,var(--ai-chat-primary) 0%,var(--ai-chat-secondary) 100%);color:#fff;border-bottom-right-radius:4px}.ai-chat-message.agent .ai-chat-message-bubble{background:linear-gradient(135deg,#ecfdf5 0%,#d1fae5 100%);color:#065f46;border-bottom-left-radius:4px;border:1px solid #a7f3d0}.ai-chat-message-time{font-size:11px;color:var(--ai-chat-text-secondary);margin-top:4px}.ai-chat-message.user .ai-chat-message-time{text-align:right}.ai-chat-typing{display:flex;gap:4px;padding:14px 18px;background:#fff;border-radius:18px;border-bottom-left-radius:4px;width:-webkit-fit-content;width:-moz-fit-content;width:fit-content;box-shadow:0 2px 8px rgba(0,0,0,.05)}.ai-chat-typing span{width:8px;height:8px;background:var(--ai-chat-primary);border-radius:50%;animation:typing 1.4s infinite ease-in-out}.ai-chat-typing span:nth-child(2){animation-delay:.2s}.ai-chat-typing span:nth-child(3){animation-delay:.4s}@keyframes typing{0%,60%,to{transform:translateY(0)}30%{transform:translateY(-8px)}}.ai-chat-system-message{text-align:center;margin:16px 0}.ai-chat-system-message span{background:var(--ai-chat-border);color:var(--ai-chat-text-secondary);padding:6px 16px;border-radius:20px;font-size:12px}.ai-chat-input-area{padding:16px 20px;background:#fff;border-top:1px solid var(--ai-chat-border);flex-shrink:0}.ai-chat-input-wrapper{display:flex;gap:12px;align-items:flex-end}.ai-chat-input{flex:1;border:2px solid var(--ai-chat-border);border-radius:16px;padding:12px 16px;font-size:14px;font-family:inherit;resize:none;outline:none;transition:var(--ai-chat-transition);max-height:120px;line-height:1.5}.ai-chat-input:focus{border-color:var(--ai-chat-primary);box-shadow:0 0 0 4px rgba(99,102,241,.1)}.ai-chat-input::placeholder{color:var(--ai-chat-text-secondary)}.ai-chat-send-btn{width:48px;height:48px;background:linear-gradient(135deg,var(--ai-chat-primary) 0%,var(--ai-chat-secondary) 100%);border:none;border-radius:14px;cursor:pointer;display:flex;align-items:center;justify-content:center;transition:var(--ai-chat-transition);flex-shrink:0}.ai-chat-send-btn:hover:not(:disabled){transform:scale(1.05);box-shadow:0 4px 16px rgba(99,102,241,.4)}.ai-chat-send-btn:disabled{opacity:.5;cursor:not-allowed}.ai-chat-send-btn svg{width:20px;height:20px;fill:#fff}.ai-chat-actions{display:flex;gap:8px;margin-top:12px}.ai-chat-action-btn{flex:1;padding:10px;background:var(--ai-chat-bg-secondary);border:1px solid var(--ai-chat-border);border-radius:10px;font-size:13px;font-family:inherit;cursor:pointer;display:flex;align-items:center;justify-content:center;gap:6px;transition:var(--ai-chat-transition);color:var(--ai-chat-text-secondary)}.ai-chat-action-btn:hover{background:var(--ai-chat-primary);border-color:var(--ai-chat-primary);color:#fff}.ai-chat-action-btn.danger:hover{background:var(--ai-chat-danger);border-color:var(--ai-chat-danger)}.ai-chat-action-btn svg{width:16px;height:16px;fill:currentColor}.ai-chat-powered{text-align:center;padding:10px;font-size:11px;color:var(--ai-chat-text-secondary);background:#fff;border-top:1px solid var(--ai-chat-border)}.ai-chat-powered a{color:var(--ai-chat-primary);text-decoration:none}@media (max-width:480px){.ai-chat-sdk{bottom:16px!important;right:16px!important;left:16px!important}.ai-chat-window{position:fixed;bottom:0!important;right:0!important;left:0!important;top:0!important;width:100%!important;height:100%!important;border-radius:0}.ai-chat-trigger{width:56px;height:56px}}';
    },

    adjustColor: function(color, amount) {
      var hex = color.replace('#', '');
      var num = parseInt(hex, 16);
      var r = Math.min(255, Math.max(0, (num >> 16) + amount));
      var g = Math.min(255, Math.max(0, ((num >> 8) & 0x00FF) + amount));
      var b = Math.min(255, Math.max(0, (num & 0x0000FF) + amount));
      return '#' + (0x1000000 + r * 0x10000 + g * 0x100 + b).toString(16).slice(1);
    },

    createContainer: function() {
      this.container = document.createElement('div');
      this.container.className = 'ai-chat-sdk position-' + this.options.position;
      document.body.appendChild(this.container);
    },

    createTrigger: function() {
      var self = this;
      this.trigger = document.createElement('button');
      this.trigger.className = 'ai-chat-trigger';
      this.trigger.innerHTML = '<svg viewBox="0 0 24 24"><path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm0 14H6l-2 2V4h16v12z"/><path d="M7 9h2v2H7zm4 0h2v2h-2zm4 0h2v2h-2z"/></svg>';
      this.trigger.onclick = function() {
        self.toggle();
      };
      this.container.appendChild(this.trigger);

      this.badge = document.createElement('span');
      this.badge.className = 'ai-chat-badge';
      this.badge.style.display = 'none';
      this.trigger.appendChild(this.badge);
    },

    createWindow: function() {
      this.window = document.createElement('div');
      this.window.className = 'ai-chat-window';
      this.window.innerHTML = this.getWindowHTML();
      this.container.appendChild(this.window);

      this.messagesContainer = this.window.querySelector('.ai-chat-messages');
      this.input = this.window.querySelector('.ai-chat-input');
      this.sendBtn = this.window.querySelector('.ai-chat-send-btn');

      this.bindWindowEvents();
    },

    getWindowHTML: function() {
      var actionsHTML = '';
      if (this.sessionMode === 'ai') {
        actionsHTML = '<button class="ai-chat-action-btn" data-action="transfer"><svg viewBox="0 0 24 24"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/></svg>转人工</button>';
      } else if (this.sessionMode === 'human') {
        actionsHTML = '<button class="ai-chat-action-btn danger" data-action="leave"><svg viewBox="0 0 24 24"><path d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/></svg>离开会话</button>';
      }

      return '<div class="ai-chat-header">' +
        '<div class="ai-chat-header-left">' +
          '<div class="ai-chat-avatar">AI</div>' +
          '<div class="ai-chat-header-info">' +
            '<h3>' + this.options.title + '</h3>' +
            '<div class="ai-chat-status"><span class="ai-chat-status-dot"></span>' + this.options.subtitle + '</div>' +
          '</div>' +
        '</div>' +
        '<div class="ai-chat-header-actions">' +
          '<button class="ai-chat-header-btn" data-action="minimize" title="最小化"><svg viewBox="0 0 24 24"><path d="M19 13H5v-2h14v2z"/></svg></button>' +
        '</div>' +
      '</div>' +
      '<div class="ai-chat-messages"></div>' +
      '<div class="ai-chat-input-area">' +
        '<div class="ai-chat-input-wrapper">' +
          '<textarea class="ai-chat-input" placeholder="' + this.options.placeholder + '" rows="1"></textarea>' +
          '<button class="ai-chat-send-btn" disabled><svg viewBox="0 0 24 24"><path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/></svg></button>' +
        '</div>' +
        '<div class="ai-chat-actions">' + actionsHTML + '</div>' +
      '</div>' +
      (this.options.showPoweredBy ? '<div class="ai-chat-powered">Powered by <a href="#">AI Chat SDK</a></div>' : '');
    },

    bindWindowEvents: function() {
      var self = this;

      this.input.addEventListener('input', function() {
        self.sendBtn.disabled = !self.input.value.trim();
        self.input.style.height = 'auto';
        self.input.style.height = Math.min(self.input.scrollHeight, 120) + 'px';
      });

      this.input.addEventListener('keydown', function(e) {
        if (e.key === 'Enter' && !e.shiftKey) {
          e.preventDefault();
          self.sendMessage();
        }
      });

      this.sendBtn.addEventListener('click', function() {
        self.sendMessage();
      });

      this.window.querySelector('.ai-chat-header-btn[data-action="minimize"]').addEventListener('click', function() {
        self.close();
      });

      this.window.addEventListener('click', function(e) {
        var btn = e.target.closest('.ai-chat-action-btn');
        if (btn) {
          var action = btn.dataset.action;
          if (action === 'transfer') {
            self.transferToAgent();
          } else if (action === 'leave') {
            self.leaveSession();
          }
        }
      });
    },

    bindEvents: function() {
      var self = this;
      document.addEventListener('click', function(e) {
        if (self.isOpen && !self.container.contains(e.target)) {
          self.close();
        }
      });
    },

    open: function() {
      this.isOpen = true;
      this.window.classList.add('open');
      this.trigger.classList.add('active');
      this.unreadCount = 0;
      this.updateBadge();
      this.input.focus();

      if (this.messages.length === 0) {
        this.showWelcome();
      }

      if (typeof this.options.onOpen === 'function') {
        this.options.onOpen();
      }
    },

    close: function() {
      this.isOpen = false;
      this.window.classList.remove('open');
      this.trigger.classList.remove('active');

      if (typeof this.options.onClose === 'function') {
        this.options.onClose();
      }
    },

    toggle: function() {
      if (this.isOpen) {
        this.close();
      } else {
        this.open();
      }
    },

    showWelcome: function() {
      this.messagesContainer.innerHTML = '<div class="ai-chat-welcome">' +
        '<div class="ai-chat-welcome-icon"><svg viewBox="0 0 24 24"><path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm0 14H6l-2 2V4h16v12z"/></svg></div>' +
        '<h4>您好！</h4>' +
        '<p>' + this.options.welcomeMessage + '</p>' +
      '</div>';
    },

    sendMessage: function() {
      var content = this.input.value.trim();
      if (!content) return;

      this.addMessage('user', content);
      this.input.value = '';
      this.input.style.height = 'auto';
      this.sendBtn.disabled = true;

      this.savePersistedData();

      if (typeof this.options.onMessage === 'function') {
        this.options.onMessage({
          type: 'user',
          content: content
        });
      }

      if (this.sessionMode === 'ai') {
        this.callAI(content);
      } else if (this.sessionMode === 'human' && this.currentRecordId) {
        this.sendToAgent(content);
      }
    },

    addMessage: function(role, content, options) {
      options = options || {};
      this.messages.push({
        role: role,
        content: content,
        timestamp: Date.now()
      });

      var welcomeEl = this.messagesContainer.querySelector('.ai-chat-welcome');
      if (welcomeEl) {
        welcomeEl.remove();
      }

      var messageEl = document.createElement('div');
      messageEl.className = 'ai-chat-message ' + role;

      var avatarText = role === 'ai' ? 'AI' : role === 'agent' ? '客服' : '我';
      var nameText = role === 'ai' ? 'AI客服' : role === 'agent' ? '客服人员' : '我';

      messageEl.innerHTML = '<div class="ai-chat-message-avatar">' + avatarText + '</div>' +
        '<div class="ai-chat-message-content">' +
          '<div class="ai-chat-message-name">' + nameText + '</div>' +
          '<div class="ai-chat-message-bubble">' + this.escapeHtml(content) + '</div>' +
          '<div class="ai-chat-message-time">' + this.formatTime(Date.now()) + '</div>' +
        '</div>';

      this.messagesContainer.appendChild(messageEl);
      this.scrollToBottom();

      if (!this.isOpen && role !== 'user') {
        this.unreadCount++;
        this.updateBadge();
      }

      this.savePersistedData();
    },

    addSystemMessage: function(content) {
      var messageEl = document.createElement('div');
      messageEl.className = 'ai-chat-system-message';
      messageEl.innerHTML = '<span>' + this.escapeHtml(content) + '</span>';
      this.messagesContainer.appendChild(messageEl);
      this.scrollToBottom();
    },

    showTyping: function() {
      var typingEl = document.createElement('div');
      typingEl.className = 'ai-chat-message ai';
      typingEl.id = 'ai-chat-typing-indicator';
      typingEl.innerHTML = '<div class="ai-chat-message-avatar">AI</div>' +
        '<div class="ai-chat-typing"><span></span><span></span><span></span></div>';
      this.messagesContainer.appendChild(typingEl);
      this.scrollToBottom();
    },

    hideTyping: function() {
      var typingEl = document.getElementById('ai-chat-typing-indicator');
      if (typingEl) {
        typingEl.remove();
      }
    },

    callAI: function(query) {
      var self = this;
      this.showTyping();

      fetch(this.options.apiEndpoint + '/chat', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          query: query,
          userId: this.userId,
          sessionId: this.sessionId
        })
      })
      .then(function(response) {
        return response.json();
      })
      .then(function(data) {
        self.hideTyping();
        if (data.success && data.data) {
          self.sessionId = data.data.sessionId || self.sessionId;
          self.addMessage('ai', data.data.answer);
        } else {
          self.addMessage('ai', '抱歉，我暂时无法回答您的问题，请稍后再试。');
        }
      })
      .catch(function(error) {
        self.hideTyping();
        self.addMessage('ai', '网络错误，请稍后再试。');
        if (typeof self.options.onError === 'function') {
          self.options.onError(error);
        }
      });
    },

    transferToAgent: function() {
      var self = this;
      this.addSystemMessage('正在为您转接人工客服，请稍候...');

      fetch(this.options.apiEndpoint + '/customer-service/request', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          reason: '用户请求人工客服',
          aiHistory: JSON.stringify(this.messages)
        })
      })
      .then(function(response) {
        return response.json();
      })
      .then(function(data) {
        if (data.code === 200) {
          self.sessionMode = 'human';
          self.currentRecordId = data.data.recordId;
          self.addSystemMessage('已提交转人工请求，请等待客服接入...');
          self.updateActionsHTML();
        } else {
          self.addSystemMessage('转接失败：' + (data.message || '未知错误'));
        }
      })
      .catch(function(error) {
        self.addSystemMessage('转接失败，请稍后再试');
        if (typeof self.options.onError === 'function') {
          self.options.onError(error);
        }
      });
    },

    sendToAgent: function(content) {
      var self = this;

      fetch(this.options.apiEndpoint + '/customer-service/chat/' + this.currentRecordId + '/message', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          content: content,
          senderType: 'user'
        })
      })
      .catch(function(error) {
        if (typeof self.options.onError === 'function') {
          self.options.onError(error);
        }
      });
    },

    leaveSession: function() {
      var self = this;

      fetch(this.options.apiEndpoint + '/customer-service/chat/' + this.currentRecordId + '/leave', {
        method: 'POST'
      })
      .then(function() {
        self.sessionMode = 'ai';
        self.currentRecordId = null;
        self.addSystemMessage('已离开人工客服，转回AI客服');
        self.updateActionsHTML();
      })
      .catch(function(error) {
        if (typeof self.options.onError === 'function') {
          self.options.onError(error);
        }
      });
    },

    updateActionsHTML: function() {
      var actionsContainer = this.window.querySelector('.ai-chat-actions');
      if (this.sessionMode === 'ai') {
        actionsContainer.innerHTML = '<button class="ai-chat-action-btn" data-action="transfer"><svg viewBox="0 0 24 24"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/></svg>转人工</button>';
      } else {
        actionsContainer.innerHTML = '<button class="ai-chat-action-btn danger" data-action="leave"><svg viewBox="0 0 24 24"><path d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/></svg>离开会话</button>';
      }
    },

    updateBadge: function() {
      if (this.unreadCount > 0) {
        this.badge.textContent = this.unreadCount > 99 ? '99+' : this.unreadCount;
        this.badge.style.display = 'flex';
      } else {
        this.badge.style.display = 'none';
      }
    },

    scrollToBottom: function() {
      this.messagesContainer.scrollTop = this.messagesContainer.scrollHeight;
    },

    formatTime: function(timestamp) {
      var date = new Date(timestamp);
      return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
    },

    escapeHtml: function(text) {
      var div = document.createElement('div');
      div.textContent = text;
      return div.innerHTML;
    },

    generateUserId: function() {
      return 'user_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
    },

    savePersistedData: function() {
      if (!this.options.persistConversation) return;
      try {
        localStorage.setItem('ai_chat_sdk_data', JSON.stringify({
          messages: this.messages,
          sessionId: this.sessionId,
          userId: this.userId
        }));
      } catch (e) {}
    },

    loadPersistedData: function() {
      if (!this.options.persistConversation) return;
      try {
        var data = localStorage.getItem('ai_chat_sdk_data');
        if (data) {
          var parsed = JSON.parse(data);
          this.messages = parsed.messages || [];
          this.sessionId = parsed.sessionId;
          if (parsed.userId) {
            this.userId = parsed.userId;
          }
          this.renderMessages();
        }
      } catch (e) {}
    },

    renderMessages: function() {
      if (this.messages.length === 0) return;

      var welcomeEl = this.messagesContainer.querySelector('.ai-chat-welcome');
      if (welcomeEl) {
        welcomeEl.remove();
      }

      var self = this;
      this.messages.forEach(function(msg) {
        var messageEl = document.createElement('div');
        messageEl.className = 'ai-chat-message ' + msg.role;

        var avatarText = msg.role === 'ai' ? 'AI' : msg.role === 'agent' ? '客服' : '我';
        var nameText = msg.role === 'ai' ? 'AI客服' : msg.role === 'agent' ? '客服人员' : '我';

        messageEl.innerHTML = '<div class="ai-chat-message-avatar">' + avatarText + '</div>' +
          '<div class="ai-chat-message-content">' +
            '<div class="ai-chat-message-name">' + nameText + '</div>' +
            '<div class="ai-chat-message-bubble">' + self.escapeHtml(msg.content) + '</div>' +
            '<div class="ai-chat-message-time">' + self.formatTime(msg.timestamp) + '</div>' +
          '</div>';

        self.messagesContainer.appendChild(messageEl);
      });

      this.scrollToBottom();
    },

    clearMessages: function() {
      this.messages = [];
      this.sessionId = null;
      this.messagesContainer.innerHTML = '';
      this.showWelcome();
      localStorage.removeItem('ai_chat_sdk_data');
    },

    destroy: function() {
      this.container.remove();
      var style = document.getElementById('ai-chat-sdk-styles');
      if (style) {
        style.remove();
      }
    }
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = AIChatSDK;
  } else {
    global.AIChatSDK = AIChatSDK;
  }
})(typeof window !== 'undefined' ? window : this);
