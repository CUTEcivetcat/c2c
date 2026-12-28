import request from './request'

// ==================== AI 智能发布 ====================
// 多模态识别商品图片（1~6 张）→ 生成标题/描述/分类/成色/瑕疵/配件 + 价格区间/建议价/依据
// 兼容旧调用：intelligentPublish(imageUrl, categoryId) 或 intelligentPublish({ imageUrls, categoryId, forceRefresh })
export const intelligentPublish = (payloadOrUrl, categoryId) => {
  const payload = typeof payloadOrUrl === 'string'
    ? { imageUrl: payloadOrUrl, categoryId }
    : payloadOrUrl
  return request.post('/ai/intelligent-publish', payload, { timeout: 30000 })
}

// 上报用户是否采纳/修改 AI 建议（用于评测指标）
export const submitAiPublishFeedback = (data) =>
  request.post('/ai/publish/feedback', data).catch(() => null)

// ==================== AI 智能客服 ====================
// 助手会话内发消息（替代 /im/message）；返回 { messageId, content, source }
export const aiChat = (conversationId, content) => request.post('/ai/chat', { conversationId, content })
// 快捷问题 Top8（聊天页 chips）
export const getFaqSuggestions = () => request.get('/ai/chat/faq-suggestions')
// 助手状态：enabled 总开关 / modelConfigured 是否已接入大模型
export const getAssistantStatus = () => request.get('/ai/chat/status')
