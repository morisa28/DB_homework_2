package com.example.library.service;

import com.example.library.dto.ReaderRegisterDTO;
import com.example.library.entity.Reader;
import com.example.library.entity.UserAccount;
import com.example.library.exception.BusinessException;
import com.example.library.mapper.ReaderMapper;
import com.example.library.mapper.UserAccountMapper;
import com.example.library.utils.JwtUtils;
import com.example.library.vo.LoginVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserAccountMapper userAccountMapper;
    @Mock
    private ReaderMapper readerMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtils jwtUtils;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userAccountMapper, readerMapper, passwordEncoder, jwtUtils);
    }

    @Test
    void registerReaderCreatesReaderAccountAndReturnsLoginSession() {
        ReaderRegisterDTO dto = validRegisterDTO();
        when(userAccountMapper.selectByUsername("reader001")).thenReturn(null);
        when(passwordEncoder.encode("reader123456")).thenReturn("encoded-password");
        doAnswer(invocation -> {
            Reader reader = invocation.getArgument(0);
            reader.setId(11L);
            return 1;
        }).when(readerMapper).insert(any(Reader.class));
        doAnswer(invocation -> {
            UserAccount account = invocation.getArgument(0);
            account.setId(21L);
            return 1;
        }).when(userAccountMapper).insert(any(UserAccount.class));
        when(jwtUtils.generateToken(21L, "reader001", "赵读者", 3, 11L, 0))
                .thenReturn("reader-token");

        LoginVO login = authService.registerReader(dto);

        assertThat(login.getToken()).isEqualTo("reader-token");
        assertThat(login.getUser().getRole()).isEqualTo(3);
        assertThat(login.getUser().getReaderId()).isEqualTo(11L);

        ArgumentCaptor<Reader> readerCaptor = ArgumentCaptor.forClass(Reader.class);
        verify(readerMapper).insert(readerCaptor.capture());
        Reader reader = readerCaptor.getValue();
        assertThat(reader.getReaderNo()).startsWith("R");
        assertThat(reader.getName()).isEqualTo("赵读者");
        assertThat(reader.getGender()).isEqualTo(1);
        assertThat(reader.getPhone()).isEqualTo("13600000000");
        assertThat(reader.getDepartment()).isEqualTo("软件学院");
        assertThat(reader.getStatus()).isEqualTo(1);
        assertThat(reader.getMaxBorrowCount()).isEqualTo(5);

        ArgumentCaptor<UserAccount> accountCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountMapper).insert(accountCaptor.capture());
        UserAccount account = accountCaptor.getValue();
        assertThat(account.getUsername()).isEqualTo("reader001");
        assertThat(account.getPassword()).isEqualTo("encoded-password");
        assertThat(account.getRealName()).isEqualTo("赵读者");
        assertThat(account.getRole()).isEqualTo(3);
        assertThat(account.getStatus()).isEqualTo(1);
        assertThat(account.getReaderId()).isEqualTo(11L);
    }

    @Test
    void registerReaderRejectsDuplicateUsername() {
        ReaderRegisterDTO dto = validRegisterDTO();
        when(userAccountMapper.selectByUsername("reader001")).thenReturn(new UserAccount());

        assertThatThrownBy(() -> authService.registerReader(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("用户名已存在");

        verify(readerMapper, never()).insert(any(Reader.class));
        verify(userAccountMapper, never()).insert(any(UserAccount.class));
    }

    @Test
    void registerReaderRejectsMismatchedPasswordConfirmation() {
        ReaderRegisterDTO dto = validRegisterDTO();
        dto.setConfirmPassword("different-password");

        assertThatThrownBy(() -> authService.registerReader(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("两次输入的密码不一致");

        verify(userAccountMapper, never()).selectByUsername(eq("reader001"));
        verify(readerMapper, never()).insert(any(Reader.class));
        verify(userAccountMapper, never()).insert(any(UserAccount.class));
    }

    private ReaderRegisterDTO validRegisterDTO() {
        ReaderRegisterDTO dto = new ReaderRegisterDTO();
        dto.setUsername("reader001");
        dto.setPassword("reader123456");
        dto.setConfirmPassword("reader123456");
        dto.setName("赵读者");
        dto.setGender(1);
        dto.setPhone("13600000000");
        dto.setDepartment("软件学院");
        return dto;
    }
}
