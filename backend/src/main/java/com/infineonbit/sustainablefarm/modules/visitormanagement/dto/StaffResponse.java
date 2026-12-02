package com.infineonbit.sustainablefarm.modules.visitormanagement.dto;

import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.Staff;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.StaffRole;

import java.time.Instant;

/**
 * API representation of a staff member / guide (A5).
 */
public class StaffResponse {

    private Long id;
    /** The person of the shared directory (staff.api): its account and module roles hang on it. */
    private Long personId;
    private String fullName;
    private StaffRole role;
    private String email;
    private String phone;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;

    /** @param person the person of the staff row, from the staff referential */
    public static StaffResponse from(Staff s, PersonDto person) {
        StaffResponse r = new StaffResponse();
        r.id = s.getId();
        r.personId = person.id();
        r.fullName = person.fullName();
        r.role = s.getRole();
        r.email = person.email();
        r.phone = person.phone();
        r.active = s.isActive();
        r.createdAt = s.getCreatedAt();
        r.updatedAt = s.getUpdatedAt();
        return r;
    }

    public Long getPersonId() {
        return personId;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public StaffRole getRole() {
        return role;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setId(Long id) { this.id = id; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setRole(StaffRole role) { this.role = role; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setActive(boolean active) { this.active = active; }
}