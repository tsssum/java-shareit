package ru.practicum.shareit.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exceptions.ConflictException;
import ru.practicum.shareit.exceptions.NotFoundException;
import ru.practicum.shareit.user.dto.UserDTO;
import ru.practicum.shareit.user.dto.UserMapper;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class UserServiceImpl implements UserService {
    private final UserRepository repository;

    @Override
    public List<UserDTO> getAllUsers() {
        return repository.findAll().stream()
                .map(UserMapper::mapToUserDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public UserDTO saveUser(UserDTO userDto) {
        if (repository.existsByEmailIgnoreCase(userDto.getEmail())) {
            throw new ConflictException("Email уже используется");
        }
        User user = UserMapper.mapToUser(userDto);
        return UserMapper.mapToUserDto(repository.save(user));
    }

    @Override
    public UserDTO getUserById(Long id) {
        User user = findById(id);
        return UserMapper.mapToUserDto(user);
    }

    @Override
    @Transactional
    public UserDTO updateUser(Long id, UserDTO updates) {
        User existing = findById(id);

        if (updates.getName() != null && !updates.getName().isBlank()) {
            existing.setName(updates.getName());
        }
        if (updates.getEmail() != null && !updates.getEmail().isBlank()) {
            if (repository.existsByEmailIgnoreCaseAndIdNot(updates.getEmail(), id)) {
                throw new ConflictException("Почта уже используется");
            }

            existing.setEmail(updates.getEmail());
        }
        return UserMapper.mapToUserDto(repository.save(existing));
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = findById(id);
        repository.delete(user);
    }

    private User findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + id));
    }
}