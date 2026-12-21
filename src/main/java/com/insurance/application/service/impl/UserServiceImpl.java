package com.insurance.application.service.impl;

import java.util.List;
import java.util.Set;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.PasswordResetForm;
import com.insurance.application.dto.UserForm;
import com.insurance.application.dto.Views.AssigneeOption;
import com.insurance.application.dto.Views.UserView;
import com.insurance.application.entity.Role;
import com.insurance.application.entity.User;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.repository.RoleRepository;
import com.insurance.application.repository.UserRepository;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.UserService;
import com.insurance.application.util.CurrentUser;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final SessionRegistry sessionRegistry;

    public UserServiceImpl(UserRepository users, RoleRepository roles, PasswordEncoder encoder, AuditService audit,
                           SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserView> listAll() {
        return users.findAllByOrderByUsername().stream()
                .map(u -> new UserView(u.getId(), u.getUsername(), u.getFullName(), u.getEmail(), u.isEnabled(),
                        u.getRoles().stream().map(Role::getName).sorted().toList()))
                .toList();
    }

    @Override
    @Transactional
    public void create(UserForm form) {
        String username = form.getUsername().trim();
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new BusinessRuleException("That username is already in use.");
        }
        if (users.existsByEmailIgnoreCase(form.getEmail().trim())) {
            throw new BusinessRuleException("That email address is already in use.");
        }
        Role role = roles.findByName(form.getRole())
                .orElseThrow(() -> new BusinessRuleException("Unknown role."));
        User user = User.create();
        user.setUsername(username);
        user.setFullName(form.getFullName().trim());
        user.setEmail(form.getEmail().trim());
        user.setPasswordHash(encoder.encode(form.getPassword()));
        user.setEnabled(true);
        user.setRoles(Set.of(role));
        users.save(user);
        audit.log("USER_CREATED", "User", user.getId(), username + " as " + role.getName());
    }

    @Override
    @Transactional
    public void setEnabled(Long id, boolean enabled) {
        User user = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!enabled && user.getUsername().equals(CurrentUser.username())) {
            throw new BusinessRuleException("You cannot disable your own account.");
        }
        if (!enabled && user.isEnabled() && isAdmin(user) && users.countByEnabledTrueAndRoles_Name(ADMIN) <= 1) {
            throw new BusinessRuleException("You cannot disable the last enabled administrator.");
        }
        user.setEnabled(enabled);
        if (!enabled) {
            endSessions(user.getUsername());
        }
        audit.log(enabled ? "USER_ENABLED" : "USER_DISABLED", "User", id, user.getUsername());
    }

    @Override
    @Transactional
    public void changeRole(Long id, String roleName) {
        User user = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Role role = roles.findByName(roleName).orElseThrow(() -> new BusinessRuleException("Unknown role."));
        if (user.getUsername().equals(CurrentUser.username()) && !ADMIN.equals(roleName)) {
            throw new BusinessRuleException("You cannot remove your own administrator role.");
        }
        if (isAdmin(user) && !ADMIN.equals(roleName) && user.isEnabled()
                && users.countByEnabledTrueAndRoles_Name(ADMIN) <= 1) {
            throw new BusinessRuleException("You cannot change the role of the last enabled administrator.");
        }
        user.setRoles(new java.util.HashSet<>(Set.of(role)));
        endSessions(user.getUsername()); // the user signs in again and gets the new permissions
        audit.log("USER_ROLE_CHANGED", "User", id, user.getUsername() + " to " + roleName);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, PasswordResetForm form) {
        User user = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setPasswordHash(encoder.encode(form.getPassword()));
        endSessions(user.getUsername());
        audit.log("USER_PASSWORD_RESET", "User", id, user.getUsername());
    }

    private static final String ADMIN = "ADMIN";

    private static boolean isAdmin(User user) {
        return user.getRoles().stream().anyMatch(r -> ADMIN.equals(r.getName()));
    }

    /** Signs the user out everywhere so a disabled account, new role or new password takes effect straight away. */
    private void endSessions(String username) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof org.springframework.security.core.userdetails.UserDetails details
                    && details.getUsername().equals(username)) {
                sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssigneeOption> assignees() {
        return users.findByEnabledTrueOrderByFullName().stream()
                .map(u -> new AssigneeOption(u.getId(), u.getFullName())).toList();
    }
}
