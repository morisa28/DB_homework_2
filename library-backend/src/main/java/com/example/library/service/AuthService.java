package com.example.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.library.dto.ReaderRegisterDTO;
import com.example.library.entity.Reader;
import com.example.library.entity.UserAccount;
import com.example.library.exception.BusinessException;
import com.example.library.mapper.ReaderMapper;
import com.example.library.mapper.UserAccountMapper;
import com.example.library.utils.JwtUtils;
import com.example.library.vo.LoginVO;
import com.example.library.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final int ROLE_READER = 3;
    private static final int DEFAULT_READER_MAX_BORROW_COUNT = 5;
    private static final DateTimeFormatter READER_NO_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final UserAccountMapper userAccountMapper;
    private final ReaderMapper readerMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Transactional
    public LoginVO registerReader(ReaderRegisterDTO dto) {
        String username = trim(dto.getUsername());
        String password = dto.getPassword();
        String confirmPassword = dto.getConfirmPassword();
        if (!password.equals(confirmPassword)) {
            throw new BusinessException("两次输入的密码不一致");
        }
        if (userAccountMapper.selectByUsername(username) != null) {
            throw new BusinessException("用户名已存在");
        }

        String phone = trimToNull(dto.getPhone());
        if (phone != null && readerMapper.selectCount(new LambdaQueryWrapper<Reader>().eq(Reader::getPhone, phone)) > 0) {
            throw new BusinessException("手机号已注册");
        }

        Reader reader = new Reader();
        reader.setReaderNo(generateReaderNo());
        reader.setName(trim(dto.getName()));
        reader.setGender(dto.getGender() == null ? 2 : dto.getGender());
        reader.setPhone(phone);
        reader.setDepartment(trimToNull(dto.getDepartment()));
        reader.setStatus(1);
        reader.setMaxBorrowCount(DEFAULT_READER_MAX_BORROW_COUNT);
        readerMapper.insert(reader);

        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setPassword(passwordEncoder.encode(password));
        account.setRealName(reader.getName());
        account.setRole(ROLE_READER);
        account.setReaderId(reader.getId());
        account.setStatus(1);
        account.setSessionVersion(0);
        userAccountMapper.insert(account);

        String token = jwtUtils.generateToken(
                account.getId(),
                account.getUsername(),
                account.getRealName(),
                account.getRole(),
                account.getReaderId(),
                account.getSessionVersion()
        );
        return new LoginVO(token, new UserVO(
                account.getId(),
                account.getUsername(),
                account.getRealName(),
                account.getRole(),
                account.getReaderId()
        ));
    }

    private String generateReaderNo() {
        int suffix = ThreadLocalRandom.current().nextInt(1000, 10000);
        return "R" + LocalDateTime.now().format(READER_NO_TIME_FORMAT) + suffix;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
