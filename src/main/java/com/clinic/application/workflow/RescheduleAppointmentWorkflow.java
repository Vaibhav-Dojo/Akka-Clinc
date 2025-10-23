package com.clinic.application.workflow;

import akka.Done;
import akka.javasdk.annotations.Component;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.workflow.Workflow;
import com.clinic.application.entity.AppointmentEntity;
import com.clinic.application.entity.ScheduleEntity;
import com.clinic.domain.state.RescheduleAppointmentState;
import com.clinic.domain.Schedule;
import dev.langchain4j.exception.HttpException;

import java.time.Duration;
import java.time.LocalDateTime;


@Component(id = "reschedule-appointment")
public class RescheduleAppointmentWorkflow extends Workflow<RescheduleAppointmentState> {
    private static final Duration DEFAULT_DURATION = Duration.ofMinutes(30);
    private final ComponentClient componentClient;
    public RescheduleAppointmentWorkflow(ComponentClient componentClient) { this.componentClient = componentClient;}
    public record RescheduleAppointmentCommand(String appointmentId, LocalDateTime newDateTime, LocalDateTime oldDateTime, String newDoctorId, String oldDoctorId) {}


    public Effect<Done> startReschedule(RescheduleAppointmentCommand cmd){
        System.out.println("#Starting Reschedule Workflow");
        var state = new RescheduleAppointmentState(cmd.appointmentId, cmd.newDateTime, cmd.oldDateTime, cmd.newDoctorId, cmd.oldDoctorId);

        return effects()
                .updateState(state)
                .transitionTo(RescheduleAppointmentWorkflow::createNewTimeSlot)
                .thenReply(Done.getInstance());
    }

    public StepEffect createNewTimeSlot() {
        System.out.println("#Creating new time slot");
        var scheduleId = new Schedule.ScheduleId(currentState().newDoctorId(), currentState().newDateTime().toLocalDate());
        var scheduleCmd = new ScheduleEntity.ScheduleAppointmentData(currentState().newDateTime().toLocalTime(), DEFAULT_DURATION, currentState().appointmentId());
        try {
            componentClient
                    .forKeyValueEntity(scheduleId.toString())
                    .method(ScheduleEntity::scheduleAppointment)
                    .invoke(scheduleCmd);
            return stepEffects().thenTransitionTo(RescheduleAppointmentWorkflow::updateAppointment);
        } catch (Exception ex) {
            throw new HttpException(404, ex.getMessage() + "Could not create new time slot");
        }
    }

    public StepEffect updateAppointment(){
        System.out.println("#Updating appointment");
        var rescheduleCmd = new AppointmentEntity.RescheduleCmd(currentState().newDateTime(), currentState().newDoctorId());
        try {
            componentClient
                    .forEventSourcedEntity(currentState().appointmentId())
                    .method(AppointmentEntity::reschedule)
                    .invoke(rescheduleCmd);
            return stepEffects().thenTransitionTo(RescheduleAppointmentWorkflow::removeOldTimeSlot);
        } catch (Exception ex) {
            System.out.print(ex.getMessage());
            return stepEffects().thenTransitionTo(RescheduleAppointmentWorkflow::deleteNewTimeSlot);
        }
    }


    public StepEffect removeOldTimeSlot(){
        System.out.println("#Removing old time slot");
        var scheduleId = new Schedule.ScheduleId(currentState().oldDoctorId(), currentState().oldDateTime().toLocalDate());
        try {
            var removeTimeSlotCommand = new ScheduleEntity.RemoveTimeSlotCommand(currentState().appointmentId(), currentState().oldDateTime());
            componentClient
                    .forKeyValueEntity(scheduleId.toString())
                    .method(ScheduleEntity::removeTimeSlot)
                    .invoke(removeTimeSlotCommand);
            return stepEffects().thenEnd();
        } catch (Exception ex) {
            System.out.print(ex.getMessage());
            throw new HttpException(404, ex.getMessage());
        }
    }

    public StepEffect deleteNewTimeSlot(){
        System.out.println("#Deleting new time slot");
        var scheduleId = new Schedule.ScheduleId(currentState().newDoctorId(), currentState().newDateTime().toLocalDate());
        try {
            var removeTimeSlotCommand = new ScheduleEntity.RemoveTimeSlotCommand(currentState().appointmentId(), currentState().newDateTime());
            componentClient
                    .forKeyValueEntity(scheduleId.toString())
                    .method(ScheduleEntity::removeTimeSlot)
                    .invoke(removeTimeSlotCommand);

            return stepEffects().thenEnd();
        }  catch (Exception ex) {
            System.out.print(ex.getMessage());
            throw new HttpException(404, ex.getMessage() + "Could not delete new time slot");
        }
    }
}
