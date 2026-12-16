package com.wyntrix.library.service;

import com.wyntrix.library.domain.Role;
import com.wyntrix.library.domain.User;
import com.wyntrix.library.dto.UserRequest;
import com.wyntrix.library.dto.UserResponse;
import com.wyntrix.library.repository.LoanRepository;
import com.wyntrix.library.repository.UserRepository;
import com.wyntrix.library.error.BusinessException;
import com.wyntrix.library.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository users;
    private final LoanRepository loans;

    public UserService(UserRepository users, LoanRepository loans) {
        this.users = users;
        this.loans = loans;
    }

    public List<UserResponse> search(String q) {
        Map<Long, Long> activeLoans = loans.countActiveLoansByUser().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        return users.search(q == null ? "" : q.trim()).stream()
                .map(user -> UserResponse.from(user, activeLoans.getOrDefault(user.getId(), 0L)))
                .toList();
    }

    public UserResponse get(Long id) {
        User user = find(id);
        return UserResponse.from(user, loans.countByUserIdAndReturnedOnIsNull(id));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("A user with email " + email + " already exists");
        }
        User user = new User();
        apply(user, request);
        return UserResponse.from(users.save(user), 0);
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        User user = find(id);
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new BusinessException("A user with email " + email + " already exists");
        }
        apply(user, request);
        return UserResponse.from(users.save(user), loans.countByUserIdAndReturnedOnIsNull(id));
    }

    @Transactional
    public void delete(Long id) {
        User user = find(id);
        long onLoan = loans.countByUserIdAndReturnedOnIsNull(id);
        if (onLoan > 0) {
            throw new BusinessException(user.getName() + " still has " + onLoan
                    + " book(s) on loan. Return them before deleting the user.");
        }
        loans.deleteByUserId(id);
        users.delete(user);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> NotFoundException.user(id));
    }

    private void apply(User user, UserRequest request) {
        user.setName(request.name().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        user.setRole(request.role() == null ? Role.MEMBER : request.role());
    }
}
