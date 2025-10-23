package com.clinic.application.workflow.integration;

import akka.javasdk.testkit.TestKitSupport;
import com.clinic.application.entity.AppointmentEntity;
import com.clinic.application.entity.ScheduleEntity;
import com.clinic.application.workflow.RegisterAppointmentWorkflow;
import com.clinic.application.workflow.RescheduleAppointmentWorkflow;
import com.clinic.domain.Appointment;
import com.clinic.domain.Schedule;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;


public class RescheduleAppointmentWorkflowIntegrationTest extends TestKitSupport {

    @Test
    public void rescheduleAppointment() {
        //Create Doc Schedule
        componentClient
                .forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));

        //Register a appointment!
        componentClient
                .forWorkflow("1")
                .method(RegisterAppointmentWorkflow::startRegistration)
                .invoke(new RegisterAppointmentWorkflow.RegisterAppointmentCommand(dateTime("2031-10-20T11:00:00"), "house", "2", "issue"));

        //Wait for the workflow to finish
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be created");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertEquals(Appointment.Status.SCHEDULED, appointment.get().status());
                });

        //Check it was actually created!
        var updatedSchedule = componentClient.forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::getSchedule)
                .invoke();
        assertEquals(1, updatedSchedule.get().timeSlots().size());

        var newDateTime = dateTime("2031-10-20T12:00:00");

        //Create a rescheduling Workflow
        componentClient
                .forWorkflow("21")
                .method(RescheduleAppointmentWorkflow::startReschedule)
                .invoke(new RescheduleAppointmentWorkflow.RescheduleAppointmentCommand("1", dateTime("2031-10-20T12:00:00"), dateTime("2031-10-20T11:00:00"), "house", "house"));

        //Await for rescheduling Workflow
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be rescheduled");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertEquals(newDateTime, appointment.get().dateTime());
                });

        Optional<Appointment> appointment = componentClient
                .forEventSourcedEntity("1")
                .method(AppointmentEntity::getAppointment)
                .invoke();

        //Check the final time is equal
        assertEquals(newDateTime, appointment.get().dateTime());
    }

    @Test
    public void rescheduleAppointmentTwice() {
        //Create Doc Schedule
        componentClient
                .forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));

        //Register a appointment!
        componentClient
                .forWorkflow("1")
                .method(RegisterAppointmentWorkflow::startRegistration)
                .invoke(new RegisterAppointmentWorkflow.RegisterAppointmentCommand(dateTime("2031-10-20T11:00:00"), "house", "2", "issue"));

        //Wait for the workflow to finish
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be created");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertEquals(Appointment.Status.SCHEDULED, appointment.get().status());
                });

        //Check it was actually created!
        var updatedSchedule = componentClient.forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::getSchedule)
                .invoke();
        assertEquals(1, updatedSchedule.get().timeSlots().size());

        var newDateTime = dateTime("2031-10-20T12:00:00");

        //Create a rescheduling Workflow
        componentClient
                .forWorkflow("21")
                .method(RescheduleAppointmentWorkflow::startReschedule)
                .invoke(new RescheduleAppointmentWorkflow.RescheduleAppointmentCommand("1", newDateTime, dateTime("2031-10-20T11:00:00"), "house", "house"));

        //Await for rescheduling Workflow
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be rescheduled");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertEquals(newDateTime, appointment.get().dateTime());
                });

        Optional<Appointment> appointment = componentClient
                .forEventSourcedEntity("1")
                .method(AppointmentEntity::getAppointment)
                .invoke();

        //Check the final time is equal
        assertEquals(newDateTime, appointment.get().dateTime());


        var newNewDateTime = dateTime("2031-10-20T13:00:00");

        //Create a rescheduling Workflow
        componentClient
                .forWorkflow("22")
                .method(RescheduleAppointmentWorkflow::startReschedule)
                .invoke(new RescheduleAppointmentWorkflow.RescheduleAppointmentCommand("1", newNewDateTime, dateTime("2031-10-20T11:00:00"), "house", "house"));

        //Await for rescheduling Workflow
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be rescheduled");
                    Optional<Appointment> lastAppointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(lastAppointment.isPresent());
                    assertEquals(newNewDateTime, lastAppointment.get().dateTime());
                });

        //Check the final time is equalagain
        assertEquals(newDateTime, appointment.get().dateTime());

    }

    @Test
    public void rescheduleAppointmentToDifferentDate(){
        //Create Doc Schedule
        componentClient
                .forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));

        //Create Doc Schedule on a different day
        componentClient
                .forKeyValueEntity("house:2031-10-21")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));


        //Register a appointment!
        componentClient
                .forWorkflow("1")
                .method(RegisterAppointmentWorkflow::startRegistration)
                .invoke(new RegisterAppointmentWorkflow.RegisterAppointmentCommand(dateTime("2031-10-20T11:00:00"), "house", "2", "issue"));

        //Wait for the workflow to finish
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be created");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertEquals(Appointment.Status.SCHEDULED, appointment.get().status());
                });

        //Check it was actually created!
        var updatedSchedule = componentClient.forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::getSchedule)
                .invoke();
        assertEquals(1, updatedSchedule.get().timeSlots().size());

        var newDateTime = dateTime("2031-10-21T12:00:00");

        //Create a rescheduling Workflow
        componentClient
                .forWorkflow("21")
                .method(RescheduleAppointmentWorkflow::startReschedule)
                .invoke(new RescheduleAppointmentWorkflow.RescheduleAppointmentCommand("1", newDateTime, dateTime("2031-10-20T11:00:00"), "house", "house"));

        //Await for rescheduling Workflow
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be rescheduled");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertEquals(newDateTime, appointment.get().dateTime());
                });

        Optional<Appointment> appointment = componentClient
                .forEventSourcedEntity("1")
                .method(AppointmentEntity::getAppointment)
                .invoke();

        //Check the final time is equal
        assertEquals(newDateTime, appointment.get().dateTime());

    }

    @Test
    public void rescheduleAppointmentToPastDate(){
        //Create Doc Schedule
        componentClient
                .forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));

        //Create Doc Schedule
        componentClient
                .forKeyValueEntity("house:2020-10-20")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));


        //Register a appointment!
        componentClient
                .forWorkflow("1")
                .method(RegisterAppointmentWorkflow::startRegistration)
                .invoke(new RegisterAppointmentWorkflow.RegisterAppointmentCommand(dateTime("2031-10-20T11:00:00"), "house", "2", "issue"));

        //Wait for the workflow to finish
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be created");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertEquals(Appointment.Status.SCHEDULED, appointment.get().status());
                });

        //Check it was actually created!
        var updatedSchedule = componentClient.forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::getSchedule)
                .invoke();
        assertEquals(1, updatedSchedule.get().timeSlots().size());

        var newDateTime = dateTime("2020-10-20T12:00:00");

        //Create a rescheduling Workflow
        componentClient
                .forWorkflow("21")
                .method(RescheduleAppointmentWorkflow::startReschedule)
                .invoke(new RescheduleAppointmentWorkflow.RescheduleAppointmentCommand("1", newDateTime, dateTime("2031-10-20T11:00:00"), "house", "house"));

        //Await for rescheduling Workflow
        Awaitility.await()
                .atMost(10, java.util.concurrent.TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    System.out.println("Waiting for appointment to be rescheduled");
                    Optional<Appointment> appointment = componentClient
                            .forEventSourcedEntity("1")
                            .method(AppointmentEntity::getAppointment)
                            .invoke();
                    assertTrue(appointment.isPresent());
                    assertNotEquals(newDateTime, appointment.get().dateTime());
                });

        Optional<Appointment> appointment = componentClient
                .forEventSourcedEntity("1")
                .method(AppointmentEntity::getAppointment)
                .invoke();

        //Check the final time is equal
        assertNotEquals(newDateTime, appointment.get().dateTime());
    }

    @Test
    public void rescheduleAppointmentToDifferentDoctor(){
        //Create Doc Schedule
        componentClient
                .forKeyValueEntity("house:2031-10-20")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));

        //Create Doc Schedule
        componentClient
                .forKeyValueEntity("adam:2031-10-20")
                .method(ScheduleEntity::createSchedule)
                .invoke(new Schedule.WorkingHours(time("10:00"), time("16:00")));

        //Register a appointment!
    }

    private LocalDate date(String str) {
        return LocalDate.parse(str);
    }

    private LocalTime time(String str) {
        return LocalTime.parse(str);
    }

    private LocalDateTime dateTime(String str) {
        return LocalDateTime.parse(str);
    }

    private void CreateWorkingHours(){

    }

    private void RegisterAppointment(){

    }
}
