<template>
  <div class="chat-container">
    <!-- 聊天窗口 -->
    <div class="chat-box" ref="chatBox">
      <div v-for="(msg, index) in messages" :key="index" :class="['message', msg.sender]">
        <div class="message-wrapper">
          <!-- 头像 -->
          <img 
            :src="msg.sender === 'user' ? userAvatar : botAvatar" 
            alt="avatar"
            :class="['avatar', msg.sender]"
          />
          <!-- 消息内容 -->
          <div class="message-content">
            <!-- 如果是系统消息，解析 <think> 标签并渲染 Markdown -->
            <span v-if="msg.sender === 'bot'">
              <span
                v-for="(part, idx) in parseMessageContent(msg.content)"
                :key="idx"
                :class="part.isThink && part.text.trim() ? 'think-content' : ''"
              >
                <span v-if="part.isThink && part.text.trim()">
                  <!-- 渲染思考内容的 Markdown -->
                  <span v-html="renderMarkdown(part.text)"></span>
                </span>
                <span v-else>
                  <!-- 渲染普通内容的 Markdown -->
                  <span v-html="renderMarkdown(part.text)"></span>
                </span>
                <br v-if="part.isThink && part.text.trim()">  <!-- 在思考内容后添加换行 -->
              </span>
            </span>
            <!-- 如果不是系统消息，直接显示用户输入的内容 -->
            <span v-else>{{ msg.content }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 输入框区域（固定底部） -->
    <div class="input-area">
      <el-input
        v-model="inputMessage"
        placeholder="请输入消息"
        class="input"
        @keyup.enter="sendMessage"
      ></el-input>
      <el-button type="primary" size="small" @click="sendMessage">发送</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue';
import axios from 'axios';
import { marked } from 'marked';

const inputMessage = ref("");
const messages = ref([]);
const userAvatar = ref("/images/user.png");
const botAvatar = ref("/images/robot.png");

//渲染 Markdown内容
const renderMarkdown = (content) => {
  return marked(content);
};

//解析消息内容，分离<think>标签
const parseMessageContent = (content) => {
  const parts = [];
  let remaining = content;
  
  while (remaining.includes('<think>') && remaining.includes('</think>')) {
    const thinkStart = remaining.indexOf('<think>');
    const thinkEnd = remaining.indexOf('</think>') + '</think>'.length;
    
    // 添加普通内容
    if (thinkStart > 0) parts.push({ text: remaining.slice(0, thinkStart), isThink: false });

    // 提取<think>内容
    const thinkContent = remaining.slice(thinkStart + "</think>".length, thinkEnd - "</think>".length);
    parts.push({ 
      text: thinkContent,
      isThink: true 
    });

    // 更新剩余内容
    remaining = remaining.slice(thinkEnd);
  }
  
  // 添加剩余内容
  if (remaining) parts.push({ text: remaining, isThink: false });
  return parts;
};


//发送消息并流式接受AI回复
const sendMessage = () => {
  if (!inputMessage.value.trim()) return;

  // 添加用户消息
  const userMesg = {sender: "user", content: inputMessage.value};
  messages.value.push(userMesg);

  // 清空输入框
  const userText = inputMessage.value;
  inputMessage.value = "";

  // 添加空的AI消息
  const botMesg = { sender: "bot", content: "" };
  messages.value.push(botMesg);

  // 立即滚动到底部（用户消息发出后）
  scrollToBottom();

  // 使用 EventSource 流式接收数据
  const eventSource = new EventSource(`http://localhost:9090/stream?prompt=${encodeURIComponent(userText)}`);

  // 监听流式返回数据，拼接AI回复内容
  eventSource.onmessage = (event) => {
    console.log(event.data);
    botMesg.content += event.data; // 累加AI回复内容

    messages.value = [...messages.value]; // 更新消息列表

    // 每次收到AI回复时滚动到底部
    scrollToBottom();
  };

  // 监听错误结束事件
  eventSource.onerror = () => {
    eventSource.close();
  }
};

//获取历史数据
const loadHistory = async () => {
  try {
    const response = await axios.get('http://localhost:9090/messages');
    messages.value = response.data.map(msg => ({
      sender: msg.sender,
      content: msg.content
    }));
    // 历史数据加载完成后滚动到底部
    nextTick(scrollToBottom)
  } catch (error) {
    console.error("加载历史消息失败:", error);
  }
};

// 页面加载时获取历史消息
onMounted(loadHistory);

//滚动条滑到底部
const chatBox = ref(null); // 确保模板中的 ref="chatBox" 已定义

const scrollToBottom = () => {
  nextTick(() => {
    if (chatBox.value) {
      chatBox.value.scrollTop = chatBox.value.scrollHeight;
      // 如果需要平滑滚动：
      // chatBox.value.scrollTo({
      //   top: chatBox.value.scrollHeight,
      //   behavior: 'smooth'
      // });
    }
  });
};

</script>

<style scoped>
html, body {
  margin: 0;
  padding: 0;
  height: 100%;
}

.chat-container {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 30px);  /* 减去顶部和底部的间距 */
  width: 100%;
  max-width: 800px;
  margin: auto;
  /* border: 1px solid #ccc; */
  border-radius: 8px;
  overflow: hidden;
  background-color: #fff;
}

.chat-box {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
  background-color: #f5f5f5;
}

.message {
  display: flex;
  margin-bottom: 10px;
  justify-content: flex-start;
  align-items: flex-start;
}

.message-content {
  padding: 12px 16px;
  border-radius: 18px;
  line-height: 1.5;
  word-break: break-word;
  font-size: 15px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
  max-width: 100%;
}

.message.user{
  justify-content: flex-end;
}

.message.bot {
  justify-content: flex-start;
}

.message.user .message-content{
  background-color: #1890ff;
  color: white;
  border-top-right-radius: 4px;
}

.message.bot .message-content {
  justify-content: flex-start;
  background-color: white;
  color: #333;
  border-top-left-radius: 4px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.message-wrapper {
  display: flex;
  align-items: flex-start;
  /* max-width: 80%; */
}

.message.user .message-wrapper {
  flex-direction: row-reverse;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  border: 1px solid rgba(0, 0, 0, 0.1);
}

.think-content {
  display: block;
  font-style: italic;
  color: #666;
  font-size: 0.9em;
  margin-top: 6px;
  padding: 8px 12px;
  background-color: #f8f8f8;
  border-radius: 12px;
  border-left: 3px solid #ddd;
}

.input-area {
  display: flex;
  padding: 16px;
  background-color: white;
  border-top: 1px solid #e8e8e8;
  gap: 12px;
  align-items: center;
}

.input {
  flex: 1;
  border-radius: 20px;
  background-color: #f5f5f5;
  border: none;
  padding: 10px 16px;
  font-size: 14px;
}

.input:focus {
  background-color: white;
  box-shadow: 0 0 0 2px rgba(24, 144, 255, 0.2);
}
</style>
