package com.example.library.controller;

import com.example.library.common.Result;
import com.example.library.dto.LoginDTO;
import com.example.library.dto.ReaderRegisterDTO;
import com.example.library.entity.UserAccount;
import com.example.library.exception.BusinessException;
import com.example.library.mapper.UserAccountMapper;
import com.example.library.security.UserContext;
import com.example.library.service.AuthService;
import com.example.library.utils.JwtUtils;
import com.example.library.vo.LoginVO;
import com.example.library.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {
    private final UserAccountMapper userAccountMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        UserAccount account = userAccountMapper.selectByUsername(dto.getUsername());
        if (account == null || !passwordEncoder.matches(dto.getPassword(), account.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (!Integer.valueOf(1).equals(account.getStatus())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        account.setLastLoginTime(LocalDateTime.now());
        userAccountMapper.updateById(account);
        Integer version = account.getSessionVersion() == null ? 0 : account.getSessionVersion();
        String token = jwtUtils.generateToken(
                account.getId(),
                account.getUsername(),
                account.getRealName(),
                account.getRole(),
                account.getReaderId(),
                version
        );
        return Result.ok(new LoginVO(token, toUserVO(account)));
    }

    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody ReaderRegisterDTO dto) {
        return Result.ok(authService.registerReader(dto));
    }

    @GetMapping("/me")
    public Result<UserVO> me() {
        var current = UserContext.get();
        return Result.ok(new UserVO(current.getId(), current.getUsername(), current.getRealName(), current.getRole(), current.getReaderId()));
    }

    private UserVO toUserVO(UserAccount account) {
        return new UserVO(account.getId(), account.getUsername(), account.getRealName(), account.getRole(), account.getReaderId());
    }
}
