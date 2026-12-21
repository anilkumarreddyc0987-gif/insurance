package com.insurance.application.service;

import java.util.List;

import com.insurance.application.dto.PasswordResetForm;
import com.insurance.application.dto.UserForm;
import com.insurance.application.dto.Views.AssigneeOption;
import com.insurance.application.dto.Views.UserView;

public interface UserService {

    List<UserView> listAll();

    void create(UserForm form);

    void setEnabled(Long id, boolean enabled);

    void changeRole(Long id, String roleName);

    void resetPassword(Long id, PasswordResetForm form);

    /** Enabled users who can be assigned claims and interactions. */
    List<AssigneeOption> assignees();
}
