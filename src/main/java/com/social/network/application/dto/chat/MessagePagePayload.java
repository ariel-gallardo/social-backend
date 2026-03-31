package com.social.network.presentation.dto.chat;

import com.social.network.domain.model.Message;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessagePagePayload {
    private List<Message> items;
    private boolean hasMore;
    private int page;
    private int size;
}