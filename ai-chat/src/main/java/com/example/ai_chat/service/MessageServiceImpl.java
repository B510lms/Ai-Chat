package com.example.ai_chat.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.ai_chat.entity.Message;
import com.example.ai_chat.mapper.MessageMapper;
import org.springframework.stereotype.Service;

@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements IMessageService{

}
