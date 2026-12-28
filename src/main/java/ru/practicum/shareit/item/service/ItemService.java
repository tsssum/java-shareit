package ru.practicum.shareit.item.service;

import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemBookingDto;
import ru.practicum.shareit.item.dto.ItemDTO;

import java.util.List;

public interface ItemService {
    ItemDTO addItem(Long userId, ItemDTO itemDTO);

    ItemDTO updateItem(Long userId, Long itemId, ItemDTO itemDTO);

    ItemDTO getItem(Long itemId);

    List<ItemBookingDto> getItemsByOwner(Long userId);

    List<ItemDTO> search(String text);

    CommentDto addComment(Long userId, Long itemId, CommentDto commentDto);
}
