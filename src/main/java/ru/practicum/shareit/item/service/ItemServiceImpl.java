package ru.practicum.shareit.item.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.STATUS;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exceptions.BadRequestException;
import ru.practicum.shareit.exceptions.NotFoundException;
import ru.practicum.shareit.item.dto.*;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.CommentRepository;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {
    private final ItemRepository repository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CommentRepository commentRepository;

    @Override
    @Transactional
    public ItemDTO addItem(Long userId, ItemDTO itemDto) {
        User owner = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));
        Item item = ItemMapper.toItem(itemDto);
        item.setId(null);
        item.setOwner(owner);
        return ItemMapper.mapToItemDto(repository.save(item));
    }

    // Изменить можно название, описание и статус доступа к аренде.
    // Редактировать вещь может только её владелец.
    @Override
    @Transactional
    public ItemDTO updateItem(Long userId, Long itemId, ItemDTO itemDTO) {
        Item item = findById(itemId);

        if (item.getOwner().getId().equals(userId)) {
            ItemMapper.updateItem(item, itemDTO);
        } else {
            throw new NotFoundException("Редактировать вещь может только её владелец");
        }
        return ItemMapper.mapToItemDto(repository.save(item));
    }

    @Override
    public ItemDTO getItem(Long itemId) {
        Item item = findById(itemId);
        ItemBookingDto dto = ItemMapper.mapToItemBookingDto(item, null, null);

        List<CommentDto> comments = commentRepository.findByItemId(itemId).stream()
                .map(CommentMapper::mapToCommentDto)
                .toList();
        dto.setComments(comments);
        return dto;
    }

    // Просмотр владельцем списка всех его вещей с указанием названия и описания для каждой из них
    @Override
    public List<ItemBookingDto> getItemsByOwner(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("Пользователь не найден: " + userId);
        }

        List<Item> items = repository.findByOwnerId(userId);
        if (items.isEmpty()) {
            return List.of();
        }

        List<Booking> bookings = bookingRepository.findByItemOwnerIdAndStatus(userId, STATUS.APPROVED, Sort.by(Sort.Direction.ASC, "start", "id"));

        Map<Long, Booking> lastBookings = new HashMap<>();
        Map<Long, Booking> nextBookings = new HashMap<>();

        for (Booking booking : bookings) {
            Long itemId = booking.getItem().getId();
            if (!booking.getStart().isAfter(LocalDateTime.now())) {
                lastBookings.put(itemId, booking);
            } else {
                nextBookings.putIfAbsent(itemId, booking);
            }
        }

        Map<Long, List<CommentDto>> commentsByItemId = getCommentsByItemId(items);
        return items.stream().map(item -> {
            ItemBookingDto dto = ItemMapper.mapToItemBookingDto(item, lastBookings.get(item.getId()), nextBookings.get(item.getId()));
            dto.setComments(commentsByItemId.getOrDefault(item.getId(), List.of()));
            return dto;
        }).toList();
    }

    // система ищет вещи, содержащие этот текст в названии или описании
    @Override
    public List<ItemDTO> search(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return repository.search(text).stream().map(ItemMapper::mapToItemDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CommentDto addComment(Long userId, Long itemId, CommentDto commentDto) {
        User author = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        Item item = findById(itemId);

        if (bookingRepository.existsByItemIdAndBookerIdAndStatusAndEndLessThanEqual(itemId, userId, STATUS.APPROVED, LocalDateTime.now())) {
            Comment comment = CommentMapper.toComment(commentDto);

            comment.setAuthor(author);
            comment.setItem(item);
            comment.setCreated(LocalDateTime.now());
            return CommentMapper.mapToCommentDto(commentRepository.save(comment));
        } else {
            throw new BadRequestException("Оставить отзыв можно только после завершения аренды");
        }
    }

    private Item findById(Long itemId) {
        return repository.findById(itemId).orElseThrow(() -> new NotFoundException("Вещь с id=" + itemId + " не найдена"));
    }

    private Map<Long, List<CommentDto>> getCommentsByItemId(List<Item> items) {
        List<Long> itemIds = items.stream().map(Item::getId).toList();

        return commentRepository.findByItemIdIn(itemIds).stream().collect(Collectors.groupingBy(comment -> comment.getItem().getId(), Collectors.mapping(CommentMapper::mapToCommentDto, Collectors.toList())));
    }
}
