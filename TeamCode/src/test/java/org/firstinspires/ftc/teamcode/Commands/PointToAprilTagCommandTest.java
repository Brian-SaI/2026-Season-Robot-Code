package org.firstinspires.ftc.teamcode.Commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.firstinspires.ftc.teamcode.Subsystems.MecanumDrivetrain;
import org.firstinspires.ftc.teamcode.Subsystems.VisionSubsystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PointToAprilTagCommandTest {

    @Mock
    VisionSubsystem visionSubsystem;

    @Mock
    MecanumDrivetrain mecanumDrivetrain;

    @Captor
    ArgumentCaptor<Double> turnCaptor;

    PointToAprilTagCommand command;

    @BeforeEach
    void setUp() {
        command = new PointToAprilTagCommand(
                visionSubsystem,
                mecanumDrivetrain,
                () -> 0.0,
                () -> 0.0,
                () -> 0.0
        );
        command.initialize();
    }

    @Test
    void execute_bearingWithinDeadzonePositive_turnsZero() {
        when(visionSubsystem.getTargetBearing()).thenReturn(2.0);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(0.0, turnCaptor.getValue(), 1e-4);
    }

    @Test
    void execute_bearingWithinDeadzoneNegative_turnsZero() {
        when(visionSubsystem.getTargetBearing()).thenReturn(-2.0);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(0.0, turnCaptor.getValue(), 1e-4);
    }

    @Test
    void execute_bearingAtDeadzoneBoundaryPositive_turnsZero() {
        when(visionSubsystem.getTargetBearing()).thenReturn(2.5);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(0.0, turnCaptor.getValue(), 1e-4);
    }

    @Test
    void execute_bearingAtDeadzoneBoundaryNegative_turnsZero() {
        when(visionSubsystem.getTargetBearing()).thenReturn(-2.5);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(0.0, turnCaptor.getValue(), 1e-4);
    }

    @Test
    void execute_bearingSmallPositive_clampsToMinTurnSpeed() {
        when(visionSubsystem.getTargetBearing()).thenReturn(4.0);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(PointToAprilTagCommand.AimParams.MIN_TURN_SPEED, turnCaptor.getValue(), 1e-4);
    }

    @Test
    void execute_bearingSmallNegative_clampsToNegativeMinTurnSpeed() {
        when(visionSubsystem.getTargetBearing()).thenReturn(-4.0);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(-PointToAprilTagCommand.AimParams.MIN_TURN_SPEED, turnCaptor.getValue(), 1e-4);
    }

    @Test
    void execute_bearingLargePositive_usesCalculatedTurnSpeed() {
        when(visionSubsystem.getTargetBearing()).thenReturn(10.0);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(0.25, turnCaptor.getValue(), 1e-4);
    }

    @Test
    void execute_bearingLargeNegative_usesCalculatedTurnSpeed() {
        when(visionSubsystem.getTargetBearing()).thenReturn(-10.0);

        command.execute();

        verify(mecanumDrivetrain).driveFieldCentric(eq(0.0), eq(0.0), turnCaptor.capture());
        assertEquals(-0.25, turnCaptor.getValue(), 1e-4);
    }
}
