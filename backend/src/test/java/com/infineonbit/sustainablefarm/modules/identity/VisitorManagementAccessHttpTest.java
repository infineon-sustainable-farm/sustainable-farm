package com.infineonbit.sustainablefarm.modules.identity;

import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.service.AccountService;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDetails;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.Staff;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.StaffRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.TimeSlot;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.TimeSlotStatus;
import com.infineonbit.sustainablefarm.modules.visitormanagement.repository.StaffRepository;
import com.infineonbit.sustainablefarm.modules.visitormanagement.repository.TimeSlotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Visitor Management over HTTP with identity enabled (issue #117): the tablet survey is the only
 * route open without an account, the other routes answer 401 then 403 by role, and a guide reads
 * only the slots it leads.
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.identity.enabled=true")
class VisitorManagementAccessHttpTest {

    private static final String PASSWORD = UUID.randomUUID() + "-Test";
    private static final String BASE = "/api/visitor-management";
    private static final String ON_SITE_ANSWER = "{\"visitorName\":\"Tablet visitor\",\"rating\":5,\"comment\":\"Great tour\"}";

    @Autowired private MockMvc mockMvc;
    @Autowired private PersonDirectory people;
    @Autowired private AccountService accounts;
    @Autowired private StaffRepository staffRepository;
    @Autowired private TimeSlotRepository timeSlotRepository;

    private PersonDto account(String name, GlobalRole role) {
        String email = name.toLowerCase().replace(' ', '.') + "." + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
        PersonDto person = people.create(new PersonDetails(name, email, null, true));
        accounts.createDemoAccount(person, role, PASSWORD);
        return person;
    }

    private TestBrowser signedIn(PersonDto person) throws Exception {
        TestBrowser browser = new TestBrowser(mockMvc);
        browser.signIn(person.email(), PASSWORD).andExpect(status().isOk());
        return browser;
    }

    private void grant(PersonDto person, String role) throws Exception {
        PersonDto admin = account("Vm Admin", GlobalRole.PLATFORM_ADMIN);
        signedIn(admin).write(HttpMethod.PUT, "/api/identity/people/" + person.id() + "/module-roles/visitormanagement",
                "{\"role\":\"" + role + "\"}").andExpect(status().isOk());
    }

    private Staff guideStaff(PersonDto person) {
        Staff staff = new Staff();
        staff.setPersonId(person.id());
        staff.setRole(StaffRole.GUIDE);
        staff.setActive(true);
        return staffRepository.save(staff);
    }

    private TimeSlot slot(Staff guide, int daysAhead, int hour) {
        TimeSlot slot = new TimeSlot();
        slot.setDate(LocalDate.now().plusYears(5).plusDays(daysAhead));
        slot.setStartTime(LocalTime.of(hour, 0));
        slot.setEndTime(LocalTime.of(hour + 1, 0));
        slot.setMaxCapacity(10);
        slot.setStatus(TimeSlotStatus.AVAILABLE);
        slot.setGuide(guide);
        return timeSlotRepository.save(slot);
    }

    @Test
    void theTabletSurveyIsTheOnlyRouteOpenWithoutAnAccount() throws Exception {
        TestBrowser anonymous = new TestBrowser(mockMvc);

        anonymous.post(BASE + "/feedback/on-site", ON_SITE_ANSWER)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.origin").value("ON_SITE"));
        anonymous.post(BASE + "/feedback", ON_SITE_ANSWER).andExpect(status().isUnauthorized());
        anonymous.get(BASE + "/time-slots").andExpect(status().isUnauthorized());
        anonymous.get(BASE + "/dashboard").andExpect(status().isUnauthorized());
        // The CSRF protection still applies to the open route.
        anonymous.postWithoutCsrf(BASE + "/feedback/on-site", ON_SITE_ANSWER).andExpect(status().isForbidden());
    }

    @Test
    void receptionRunsTheDayButNeitherTheStaffNorTheEvents() throws Exception {
        PersonDto reception = account("Vm Reception", GlobalRole.MEMBER);
        grant(reception, "RECEPTION");
        TestBrowser browser = signedIn(reception);

        browser.get(BASE + "/visitors").andExpect(status().isOk());
        browser.get(BASE + "/bookings").andExpect(status().isOk());
        browser.get(BASE + "/feedback?page=0&size=5").andExpect(status().isOk());
        browser.get(BASE + "/time-slots/guides").andExpect(status().isOk());
        browser.get(BASE + "/staff").andExpect(status().isForbidden());
        browser.post(BASE + "/events", "{}").andExpect(status().isForbidden());
        browser.post(BASE + "/tour-stops", "{}").andExpect(status().isForbidden());
        browser.post(BASE + "/workshops", "{}").andExpect(status().isForbidden());
    }

    @Test
    void aGuideReadsOnlyTheSlotsItLeads() throws Exception {
        PersonDto guidePerson = account("Vm Guide", GlobalRole.MEMBER);
        PersonDto otherPerson = account("Vm Other Guide", GlobalRole.MEMBER);
        grant(guidePerson, "GUIDE");
        TimeSlot own = slot(guideStaff(guidePerson), 1, 8);
        TimeSlot other = slot(guideStaff(otherPerson), 2, 10);
        TestBrowser guide = signedIn(guidePerson);

        guide.get(BASE + "/time-slots")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(own.getId().intValue())))
                .andExpect(jsonPath("$[*].id", not(hasItem(other.getId().intValue()))))
                .andExpect(jsonPath("$[*].guideId", everyItem(org.hamcrest.Matchers.is(own.getGuide().getId().intValue()))));
        guide.get(BASE + "/time-slots/" + own.getId()).andExpect(status().isOk());
        guide.get(BASE + "/time-slots/" + other.getId()).andExpect(status().isForbidden());
        guide.get(BASE + "/registrations?timeSlotId=" + other.getId()).andExpect(status().isForbidden());
        guide.get(BASE + "/registrations?timeSlotId=" + own.getId()).andExpect(status().isOk());

        guide.get(BASE + "/visitors").andExpect(status().isForbidden());
        guide.get(BASE + "/bookings").andExpect(status().isForbidden());
        guide.get(BASE + "/feedback?page=0&size=5").andExpect(status().isForbidden());
        guide.get(BASE + "/staff").andExpect(status().isForbidden());
        guide.get(BASE + "/tour-stops").andExpect(status().isOk());
        guide.get(BASE + "/events").andExpect(status().isOk());
    }

    @Test
    void aManagerHasEveryRoute() throws Exception {
        PersonDto manager = account("Vm Manager", GlobalRole.MEMBER);
        grant(manager, "MANAGER");
        TestBrowser browser = signedIn(manager);

        browser.get(BASE + "/staff").andExpect(status().isOk());
        browser.get(BASE + "/visitors").andExpect(status().isOk());
        browser.get(BASE + "/time-slots").andExpect(status().isOk());
        browser.get(BASE + "/dashboard").andExpect(status().isOk());
    }
}
