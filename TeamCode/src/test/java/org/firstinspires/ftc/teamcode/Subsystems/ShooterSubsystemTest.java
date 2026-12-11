package org.firstinspires.ftc.teamcode.Subsystems;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShooterSubsystemTest {

    public static final double POLLEN_GEAR_RATIO = 20.0 / 21.0;
    public static final double NECTAR_GEAR_RATIO = 20.0 / 22.0;

    @Mock
    HardwareMap hardwareMap;

    @Mock
    Telemetry telemetry;

    @Mock
    VisionSubsystem visionSubsystem;

    @Mock
    DcMotorEx pollenShoot;

    @Mock
    DcMotorEx nectarShoot;

    @Mock
    Servo leftGate;

    @Mock
    Servo rightGate;

    @Mock
    VoltageSensor voltageSensor;

    @Mock
    HardwareMap.DeviceMapping<VoltageSensor> voltageSensorMapping;

    @Captor
    ArgumentCaptor<Double> pollenPowerCaptor;

    ShooterSubsystem shooter;

    @BeforeEach
    void setUp() {
        hardwareMap.voltageSensor = voltageSensorMapping;
        when(hardwareMap.get(eq(DcMotorEx.class), eq("PollenShoot"))).thenReturn(pollenShoot);
        when(hardwareMap.get(eq(DcMotorEx.class), eq("NectarShoot"))).thenReturn(nectarShoot);
        when(hardwareMap.get(eq(Servo.class), eq("Left Gate"))).thenReturn(leftGate);
        when(hardwareMap.get(eq(Servo.class), eq("Right Gate"))).thenReturn(rightGate);
        when(voltageSensorMapping.get("Expansion Hub 2")).thenReturn(voltageSensor);
        when(voltageSensor.getVoltage()).thenReturn(12.0);

        shooter = new ShooterSubsystem(hardwareMap, telemetry, visionSubsystem);
    }

    @Test
    void pollenVelocityToRPM() {
        assertEquals(0.0, shooter.pollenVelocityToRPM(0.0), 1e-2);
        assertEquals(3750.0 * POLLEN_GEAR_RATIO, shooter.pollenVelocityToRPM(1750.0), 1e-2);
        assertEquals(2142.86 * POLLEN_GEAR_RATIO, shooter.pollenVelocityToRPM(1000.0), 1e-2);
    }

    @Test
    void pollenRPMToVelocity() {
        assertEquals(0.0, shooter.pollenRPMToVelocity(0.0), 1e-2);
        assertEquals(1666.67 / POLLEN_GEAR_RATIO, shooter.pollenRPMToVelocity(3571.43), 1e-2);
        assertEquals(952.38 / POLLEN_GEAR_RATIO, shooter.pollenRPMToVelocity(2040.82), 1e-2);
    }

    @Test
    void nectarVelocityToRPM() {
        assertEquals(0.0, shooter.nectarVelocityToRPM(0.0), 1e-2);
        assertEquals(3750 * NECTAR_GEAR_RATIO, shooter.nectarVelocityToRPM(1750.0), 1e-2);
        assertEquals(2142.86 * NECTAR_GEAR_RATIO, shooter.nectarVelocityToRPM(1000.0), 1e-2);
    }

    @Test
    void nectarRPMToVelocity() {
        assertEquals(0.0, shooter.nectarRPMToVelocity(0.0), 1e-2);
        assertEquals(1666.67 / NECTAR_GEAR_RATIO, shooter.nectarRPMToVelocity(3571.43), 1e-2);
        assertEquals(952.38 / NECTAR_GEAR_RATIO, shooter.nectarRPMToVelocity(2040.82), 1e-2);
    }

    @Test
    void interpolate() {
        assertEquals(0.0, shooter.interpolate(0.0, 0.0, 0.0, 1.0, 1.0), 1e-2);
        assertEquals(0.5, shooter.interpolate(0.5, 0.0, 0.0, 1.0, 1.0), 1e-2);
        assertEquals(2.2, shooter.interpolate(1.1, 0.0, 0.0, 1.0, 2.0), 1e-2);
    }

    @Test
    void inputVoltageReadThrottledEvery250ms() throws InterruptedException {
        // Constructor already called getVoltage() once during setUp()
        verify(voltageSensor, times(1)).getVoltage();

        // Rapid periodic calls within 250ms window should not trigger additional battery reads
        for (int i = 0; i < 5; i++) {
            shooter.periodic();
        }
        verify(voltageSensor, times(1)).getVoltage();

        // Wait for 250ms threshold to pass
        Thread.sleep(260);

        shooter.periodic();
        verify(voltageSensor, times(2)).getVoltage();
    }

    @Test
    void motorVoltageUpdatedWhenSignificantlyDifferentAndNotWhenTooSimilar() {
        ShooterSubsystem.ShooterParams.POLLEN_S = 1.0;
        ShooterSubsystem.ShooterParams.POLLEN_F = 0.005;
        ShooterSubsystem.ShooterParams.POLLEN_P = 0.001;
        ShooterSubsystem.ShooterParams.NECTAR_S = 1.0;
        ShooterSubsystem.ShooterParams.NECTAR_F = 0.005;
        ShooterSubsystem.ShooterParams.NECTAR_P = 0.001;
        shooter.setPID();

        // Clear initial constructor calls to setPower(0)
        clearInvocations(pollenShoot, nectarShoot);

        // 1. Initial significant change (0 -> 3000 RPM): setPower SHOULD be called with dutyCycle = (FF 8.35V + PID 1.47V) / 12.0V
        shooter.runShooter(3000.0, 3000.0);
        verify(pollenShoot, times(1)).setPower(pollenPowerCaptor.capture());
        assertEquals(9.82 / 12.0, pollenPowerCaptor.getValue(), 1e-4);

        // 2. Insignificant change (3000.0 -> 3000.1 RPM, delta V <= 0.001V): setPower SHOULD NOT be called again
        shooter.runShooter(3000.1, 3000.1);
        verify(pollenShoot, times(1)).setPower(anyDouble());
        verify(nectarShoot, times(1)).setPower(anyDouble());

        // 3. Subsequent significant change (3000.1 -> 3500.0 RPM): setPower SHOULD be called again
        shooter.runShooter(3500.0, 3500.0);
        verify(pollenShoot, times(2)).setPower(anyDouble());
        verify(nectarShoot, times(2)).setPower(anyDouble());
    }
}
