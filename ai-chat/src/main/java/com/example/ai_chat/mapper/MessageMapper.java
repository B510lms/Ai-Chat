package com.example.ai_chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ai_chat.entity.Message;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageMapper extends BaseMapper<Message>{

}
