package com.example.ai_chat.controller;

import com.example.ai_chat.entity.Message;
import com.example.ai_chat.service.IMessageService;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.List;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
public class MessageController {
    @Autowired
    private OllamaChatModel ollamaChatModel;

    @Autowired
    private IMessageService messageService;

    @GetMapping("/messages")
    public List<Message> getMessages(){
        return messageService.list();
    }

    @GetMapping("/stream")
    public Flux<ServerSentEvent<String>> chat(String prompt){
        //用户信息
        Message umsg = new Message();
        umsg.setCreatedAt(LocalDateTime.now());
        umsg.setContent(prompt);
        umsg.setSender("user");
        messageService.save(umsg);

        StringBuilder aiResponseBuilder = new StringBuilder();

        return ollamaChatModel.stream(prompt).map(token -> {
            aiResponseBuilder.append(token);
            return ServerSentEvent.builder(token).event("message").build();
        }).doOnComplete(()->{
            System.out.println(aiResponseBuilder);
            //ai返回的信息
            Message aimsg = new Message();
            aimsg.setCreatedAt(LocalDateTime.now());
            aimsg.setContent(aiResponseBuilder.toString());
            aimsg.setSender("bot");
            messageService.save(aimsg);
        });
    }
}
