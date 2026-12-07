package io.verigate.common.security;

import io.verigate.account.AccountMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Picked up automatically by Spring Security's DaoAuthenticationProvider (single UserDetailsService bean). */
@Service
public class AccountUserDetailsService implements UserDetailsService {

    private final AccountMapper accountMapper;

    public AccountUserDetailsService(AccountMapper accountMapper) {
        this.accountMapper = accountMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        VerigateUser user = accountMapper.findLoginByEmail(email.trim().toLowerCase());
        if (user == null) {
            throw new UsernameNotFoundException("unknown account");
        }
        return user;
    }
}
