package org.firstinspires.ftc.teamcode.Subsystems;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.controller.PIDController;

import org.firstinspires.ftc.robotcore.external.Telemetry;

import java.util.function.Supplier;

public class ShooterSubsystem extends SubsystemBase {
    VisionSubsystem visionSubsystem;

    @Config
    public static class ShooterParams {
        public static double VELOCITY_THRESHOLD = 75.0;

        public static double CLOSE_DISTANCE_P = 53;
        public static double CLOSE_RPM_P = 3270.0;
        public static double FAR_DISTANCE_P = 69.0;
        public static double FAR_RPM_P = 3450;
        public static double CLOSE_DISTANCE_N = 56.5;
        public static double CLOSE_RPM_N = 3125;
        public static double FAR_DISTANCE_N = 72;
        public static double FAR_RPM_N = 3250;

        public static double POLLEN_S = 1.2;
        public static double POLLEN_F = 0.00468;
        public static double POLLEN_P = 0.08;
        public static double POLLEN_I = 0.0;
        public static double POLLEN_D = 0.0;

        public static double NECTAR_S = 1.5;
        public static double NECTAR_F = 0.00446;
        public static double NECTAR_P = 0.06;
        public static double NECTAR_I = 0.0;
        public static double NECTAR_D = 0.0;

        public static boolean RESET_PID = false;

        public static double DEFAULT_RPM_P = 3380;
        public static double DEFALUT_RPM_N = 3240;
        public static double pTargetRPM = 0.0;
        public static double nTargetRPM = 0.0;
        public static boolean autoRPM = false;
        public static double targetDistance = 0.0;
        public static long targetDistanceAgeMs = 0;
        public static long targetDistanceLastMs = 0;

        public static double LEFT_GATE_OPEN = 0.96;
        public static double RIGHT_GATE_OPEN = 0.05;
        public static double LEFT_GATE_CLOSED = 0.75;
        public static double RIGHT_GATE_CLOSED = 0.26;
    }

    static final double P_GEAR_RATIO = 20.0 / 21.0;//24.0 / 37.0;
    private static final double P_TICKS_PER_REVOLUTION = 28;

    static final double N_GEAR_RATIO = 20.0 / 22.0; // 29.0 / 43.0;
    private static final double N_TICKS_PER_REVOLUTION = 28;

    private final DcMotorEx pShooter;
    private final DcMotorEx nShooter;

    private final Servo leftGate;
    private final Servo rightGate;

    private final Telemetry telemetry;

    PIDController pollenController;
    PIDController nectarController;

    VoltageSensor batteryVoltageSensor;
    ElapsedTime voltageTimer = new ElapsedTime();
    double inputVoltage;
    double commandedPollenVoltage;
    double commandedNectarVoltage;

    public ShooterSubsystem(
            final HardwareMap hMap,
            final Telemetry telemetry,
            VisionSubsystem visionSubsystem) {
        this.telemetry = telemetry;
        this.visionSubsystem = visionSubsystem;

        pShooter = hMap.get(DcMotorEx.class, "PollenShoot");
        nShooter = hMap.get(DcMotorEx.class,"NectarShoot");
        leftGate = hMap.get(Servo.class, "Left Gate");
        rightGate = hMap.get(Servo.class, "Right Gate");
        batteryVoltageSensor = hMap.voltageSensor.get("Expansion Hub 1");
        inputVoltage = batteryVoltageSensor.getVoltage();
        voltageTimer.reset();

        pShooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        nShooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        pShooter.setDirection(DcMotorSimple.Direction.REVERSE);
        nShooter.setDirection(DcMotorSimple.Direction.FORWARD);
        pShooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        nShooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        pShooter.setPower(0);
        nShooter.setPower(0);
        commandedPollenVoltage = 0.0;
        commandedNectarVoltage = 0.0;

        setPID();
        closeGate();
        register();
    }

    public void setPID() {
        pollenController = new PIDController(ShooterParams.POLLEN_P, ShooterParams.POLLEN_I, ShooterParams.POLLEN_D);
        nectarController = new PIDController(ShooterParams.NECTAR_P, ShooterParams.NECTAR_I, ShooterParams.NECTAR_D);
    }

    @Override
    public void periodic() {
        long now = System.currentTimeMillis();
        Double distanceToTarget = visionSubsystem.getDistanceToTarget();
        telemetry.addData("Target Distance", distanceToTarget == null ? 0 : distanceToTarget);
        if (distanceToTarget != null) {
            ShooterParams.targetDistance = distanceToTarget;
            ShooterParams.targetDistanceLastMs = now;
            ShooterParams.targetDistanceAgeMs = 0;
        } else {
            ShooterParams.targetDistanceAgeMs = now - ShooterParams.targetDistanceLastMs;
        }

        if (ShooterParams.RESET_PID) {
            setPID();
            ShooterParams.RESET_PID = false;
        }

        if (voltageTimer.milliseconds() >= 250) {
            inputVoltage = batteryVoltageSensor.getVoltage();
            voltageTimer.reset();
        }

        runShooter(ShooterParams.autoRPM); // Run this every loop for now so we can tune

        telemetry.addData("Pollen RPM", getPollenRPM());
        telemetry.addData("Pollen RPM Target", ShooterParams.pTargetRPM);
        telemetry.addData("Nectar RPM", getNectarRPM());
        telemetry.addData("Nectar RPM Target", ShooterParams.nTargetRPM);
        telemetry.addData("Pollen Voltage", commandedPollenVoltage);
        telemetry.addData("Nectar Voltage", commandedNectarVoltage);
        telemetry.addData("Input Voltage", inputVoltage);
    }

    public boolean isFlywheelBrownedOut() {
        return commandedPollenVoltage >= inputVoltage || commandedNectarVoltage >= inputVoltage;
    }

    public void runShooter(double nRPM, double pRPM ) {
        ShooterParams.pTargetRPM = pRPM;
        ShooterParams.nTargetRPM = nRPM;
        ShooterParams.autoRPM = false;
        runShooter(false);
    }

    public void runShooter(boolean autoRPM) {
        ShooterParams.autoRPM = autoRPM;
        if (autoRPM && ShooterParams.targetDistanceAgeMs <= 1000) {
            ShooterParams.pTargetRPM = calculatePollenRpm(ShooterParams.targetDistance);
            ShooterParams.nTargetRPM = calculateNectarRpm(ShooterParams.targetDistance);
        } else if (autoRPM) {
            ShooterParams.pTargetRPM = ShooterParams.DEFAULT_RPM_P;
            ShooterParams.nTargetRPM = ShooterParams.DEFALUT_RPM_N;
        }
        setPollenRPM(ShooterParams.pTargetRPM);
        setNectarRPM(ShooterParams.nTargetRPM);
    }

    public boolean isTargetVelocity(boolean isPollenOnly) {
        if (isPollenOnly) {
            return Math.abs(ShooterParams.pTargetRPM - getPollenRPM()) < ShooterParams.VELOCITY_THRESHOLD;
        }
        return Math.abs(ShooterParams.pTargetRPM - getPollenRPM()) < ShooterParams.VELOCITY_THRESHOLD
            || Math.abs(ShooterParams.nTargetRPM - getNectarRPM()) < ShooterParams.VELOCITY_THRESHOLD;
    }

    public double calculatePollenRpm(double distance) {
        return interpolate(distance,
                ShooterParams.CLOSE_DISTANCE_P,
                ShooterParams.CLOSE_RPM_P,
                ShooterParams.FAR_DISTANCE_P,
                ShooterParams.FAR_RPM_P);
    }

    public double calculateNectarRpm(double distance) {
        return interpolate(distance,
                ShooterParams.CLOSE_DISTANCE_N,
                ShooterParams.CLOSE_RPM_N,
                ShooterParams.FAR_DISTANCE_N,
                ShooterParams.FAR_RPM_N);
    }

    public double interpolate(double x, double x1, double y1, double x2, double y2) {
        double slope = (y2 - y1) / (x2 - x1);
        double intercept = y1 - slope * x1;
        return slope * x + intercept;
    }
    public void openGate() {
        telemetry.addLine("Shooting");
        leftGate.setPosition(ShooterParams.LEFT_GATE_OPEN);
        rightGate.setPosition(ShooterParams.RIGHT_GATE_OPEN);
    }

    public void closeGate() {
        //kicker.setPower(0);
        leftGate.setPosition(ShooterParams.LEFT_GATE_CLOSED);
        rightGate.setPosition(ShooterParams.RIGHT_GATE_CLOSED);
    }

    void setPollenRPM(double rpm) {
        double currentVelocityTPS = pShooter.getVelocity();
        double targetVelocityTPS = pollenRPMToVelocity(rpm);
        double ff = ShooterParams.POLLEN_S + ShooterParams.POLLEN_F * targetVelocityTPS;
        double pid = pollenController.calculate(currentVelocityTPS, targetVelocityTPS);
        double commandedVoltage = rpm < 0.1 ? 0.0 : ff + pid;
        if (Math.abs(commandedVoltage - commandedPollenVoltage) > 0.001) {
            double dutyCycle = Math.min(1.0, Math.max(-1.0, commandedVoltage / inputVoltage));
            pShooter.setPower(dutyCycle);
            commandedPollenVoltage = commandedVoltage;
        }
    }

    void setNectarRPM(double rpm) {
        double currentVelocityTPS = nShooter.getVelocity();
        double targetVelocityTPS = nectarRPMToVelocity(rpm);
        double ff = ShooterParams.NECTAR_S + ShooterParams.NECTAR_F * targetVelocityTPS;
        double pid = nectarController.calculate(currentVelocityTPS, targetVelocityTPS);
        double commandedVoltage = rpm < 0.1 ? 0.0 : ff + pid;
        if (Math.abs(commandedVoltage - commandedNectarVoltage) > 0.001) {
            double dutyCycle = Math.min(1.0, Math.max(-1.0, commandedVoltage / inputVoltage));
            nShooter.setPower(dutyCycle);
            commandedNectarVoltage = commandedVoltage;
        }
    }

    double getPollenRPM() {
        return pollenVelocityToRPM(pShooter.getVelocity());
    }

    double getNectarRPM() {
        return nectarVelocityToRPM(nShooter.getVelocity());
    }

    double nectarVelocityToRPM(double ticksPerSecond) {
        return ticksPerSecond * N_GEAR_RATIO * 60.0 / N_TICKS_PER_REVOLUTION;
    }

    double pollenVelocityToRPM(double ticksPerSecond) {
        return ticksPerSecond * P_GEAR_RATIO * 60.0 / P_TICKS_PER_REVOLUTION;
    }

    double nectarRPMToVelocity(double rpm) {
        return N_TICKS_PER_REVOLUTION * (rpm / 60.0) / N_GEAR_RATIO;
    }

    double pollenRPMToVelocity(double rpm) {
        return P_TICKS_PER_REVOLUTION * (rpm / 60.0) / P_GEAR_RATIO;
    }
}