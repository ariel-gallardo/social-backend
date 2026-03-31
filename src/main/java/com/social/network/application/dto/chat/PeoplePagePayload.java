package com.social.network.presentation.dto.chat;

import com.social.network.domain.model.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PeoplePagePayload {
    private List<User> items;
    private int totalElements;
    private int totalPages;
    private int page;
    private int size;
}