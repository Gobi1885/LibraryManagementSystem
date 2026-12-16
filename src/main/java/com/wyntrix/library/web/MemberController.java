package com.wyntrix.library.web;

import com.wyntrix.library.dto.PageResponse;
import com.wyntrix.library.dto.UserRequest;
import com.wyntrix.library.dto.UserResponse;
import com.wyntrix.library.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Member endpoints. The domain still calls them users, but the library desk
 * calls them members, so the public API uses that word.
 */
@RestController
@RequestMapping("/api/members")
public class MemberController {

    private final UserService users;

    public MemberController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public PageResponse<UserResponse> search(@RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "25") int size) {
        return users.search(q, page, size);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return users.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserRequest request) {
        return users.create(request);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return users.update(id, request);
    }

    /** Takes the member off the borrowers list. The loan history is kept. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retire(@PathVariable Long id) {
        users.retire(id);
    }
}
