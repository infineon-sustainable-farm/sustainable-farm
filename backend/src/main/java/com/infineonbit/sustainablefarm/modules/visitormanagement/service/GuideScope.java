package com.infineonbit.sustainablefarm.modules.visitormanagement.service;

import com.infineonbit.sustainablefarm.core.security.CurrentUser;
import com.infineonbit.sustainablefarm.core.security.CurrentUserProvider;
import com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.Staff;
import com.infineonbit.sustainablefarm.modules.visitormanagement.repository.RegistrationRepository;
import com.infineonbit.sustainablefarm.modules.visitormanagement.repository.StaffRepository;
import com.infineonbit.sustainablefarm.modules.visitormanagement.repository.TimeSlotRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The part of the module a guide may see (ADR 0005, issue #117): the slots it guides, and the
 * registrations and briefings of those slots. A guide is the staff member whose person is the
 * signed-in user. RECEPTION, MANAGER, a platform admin, or the application without the identity
 * module see everything.
 */
@Component
public class GuideScope {

    private final ObjectProvider<CurrentUserProvider> currentUserProvider;
    private final StaffRepository staffRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final RegistrationRepository registrationRepository;

    public GuideScope(ObjectProvider<CurrentUserProvider> currentUserProvider, StaffRepository staffRepository,
            TimeSlotRepository timeSlotRepository, RegistrationRepository registrationRepository) {
        this.currentUserProvider = currentUserProvider;
        this.staffRepository = staffRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.registrationRepository = registrationRepository;
    }

    /**
     * The staff id of the signed-in guide, when the user is limited to its own slots. A guide with
     * no staff record gets an id no slot carries, so it sees nothing.
     */
    public Optional<Long> restrictedGuideId() {
        CurrentUserProvider provider = currentUserProvider.getIfAvailable();
        if (provider == null) {
            return Optional.empty();
        }
        Optional<CurrentUser> user = provider.current();
        if (user.isEmpty() || user.get().platformAdmin()
                || !user.get().roleIn(VisitorManagementRoleCatalog.MODULE)
                        .filter(VisitorManagementRoleCatalog.GUIDE::equals).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(staffRepository.findByPersonId(user.get().personId()).map(Staff::getId).orElse(-1L));
    }

    /** Keeps the items of the slots the signed-in guide leads; every item for the other roles. */
    public <T> List<T> keepOwn(List<T> items, Function<T, Long> guideIdOf) {
        Optional<Long> guideId = restrictedGuideId();
        if (guideId.isEmpty()) {
            return items;
        }
        return items.stream().filter(item -> Objects.equals(guideIdOf.apply(item), guideId.get())).toList();
    }

    /** Keeps the items attached to a slot the signed-in guide leads; every item for the other roles. */
    public <T> List<T> keepOwnBySlot(List<T> items, Function<T, Long> timeSlotIdOf) {
        Optional<Long> guideId = restrictedGuideId();
        if (guideId.isEmpty()) {
            return items;
        }
        Set<Long> ownSlots = new HashSet<>(timeSlotRepository.findIdsByGuideId(guideId.get()));
        return items.stream().filter(item -> ownSlots.contains(timeSlotIdOf.apply(item))).toList();
    }

    /** The guide of a slot, or null for a slot without one (or unknown). */
    public Long guideOfSlot(Long timeSlotId) {
        return timeSlotId == null ? null : timeSlotRepository.findGuideIdById(timeSlotId).orElse(null);
    }

    /** The guide of the slot of a registration, or null. */
    public Long guideOfRegistration(Long registrationId) {
        return registrationId == null ? null : registrationRepository.findGuideIdById(registrationId).orElse(null);
    }

    /** Refuses a slot that a restricted guide does not lead (403). */
    public void checkSlot(Long timeSlotId) {
        Optional<Long> guideId = restrictedGuideId();
        if (guideId.isPresent() && !guideId.get().equals(guideOfSlot(timeSlotId))) {
            throw notYours();
        }
    }

    /** Refuses a registration whose slot a restricted guide does not lead (403). */
    public void checkRegistration(Long registrationId) {
        Optional<Long> guideId = restrictedGuideId();
        if (guideId.isPresent() && !guideId.get().equals(guideOfRegistration(registrationId))) {
            throw notYours();
        }
    }

    private static ResponseStatusException notYours() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "A guide sees only the slots it leads.");
    }
}
