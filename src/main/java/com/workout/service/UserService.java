package com.workout.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.workout.dto.UserRequest;
import com.workout.exception.user.UserDomainException;
import com.workout.model.User;
import com.workout.repository.UserRepository;
import com.workout.dto.UpdateUserRequest;

@Service
public class UserService {
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  // もしこういうtry-catchの書き方が他に増えていくなら、共通処理として切り出すことも検討
  // だが今切り出したとしてもメソッドごとに局所的な処理すぎて浅いモジュールになる可能性があるので今は形として記憶しておく
  @Transactional
  public User registerUser(UserRequest request) {
    try {
      User user = new User(
          request.username(),
          request.age(),
          passwordEncoder.encode(request.password()));
      return userRepository.save(user);
      // 主キーでの例外キャッチ
    } catch (DataIntegrityViolationException e) {
      throw UserDomainException.conflict("ユーザー名はすでに使用されています" + request.username());
    }
  }

  @Transactional(readOnly = true)
  public User getUserById(Long id) {
    if (id == null) {
      throw new IllegalArgumentException("IDを指定してください");
    }

    return userRepository.findById(id)
        .orElseThrow(() -> UserDomainException.notFound("IDが見つかりません: " + id));
  }

  @Transactional
  public User updateUser(Long id, UpdateUserRequest request) {
    try {
      User user = getUserById(id);
      user.updateProfile(request.username(), request.age());
      return userRepository.save(user);
    } catch (DataIntegrityViolationException e) {
      throw UserDomainException.conflict("このユーザー名はすでに使用されています" + request.username());
    }
  }

  @Transactional
  public void deleteUser(Long id) {
    if (id == null) {
      throw new IllegalArgumentException("IDを指定してください");
    }
    User user = userRepository.findById(id)
        .orElseThrow(() -> UserDomainException.notFound("ID: " + id + "は存在しません"));
    userRepository.delete(user);
  }

  // password
  @Transactional
  public void changePassword(Long id, String oldPassword, String newPassword) {
    User user = getUserById(id);

    if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
      throw new IllegalArgumentException("現在のパスワードが正しくありません");
    }

    user.setPassword(passwordEncoder.encode(newPassword));
    userRepository.save(user);
  }

  // 現状ここもどこにも使われていない
  @Transactional(readOnly = true)
  public User getUserByUsername(String username) {
    return userRepository.findByUsername(username)
        .orElseThrow(() -> UserDomainException.notFound("ユーザーが見つかりません: " + username));
  }
}