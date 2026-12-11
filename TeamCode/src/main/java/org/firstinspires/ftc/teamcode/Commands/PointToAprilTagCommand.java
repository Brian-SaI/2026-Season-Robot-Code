package org.firstinspires.ftc.teamcode.Commands;

import com.acmerobotics.dashboard.config.Config;
import com.seattlesolvers.solverslib.command.CommandBase;
import com.seattlesolvers.solverslib.controller.PIDController;

import org.firstinspires.ftc.teamcode.Subsystems.MecanumDrivetrain;
import org.firstinspires.ftc.teamcode.Subsystems.VisionSubsystem;

import java.util.function.DoubleSupplier;

public class PointToAprilTagCommand extends CommandBase {

    @Config
    public static class AimParams {
        public static double AIM_P = 0.025;
        public static double AIM_D = 0.002;
        public static boolean RESET_AIM_PID = false;
        public static double MIN_TURN_SPEED = 0.15;
    }

    private final MecanumDrivetrain mecanumDrivetrain;
    private final VisionSubsystem visionSubsystem;

    PIDController autoAimController;
    private final DoubleSupplier turn;
    private final DoubleSupplier forward;
    private final DoubleSupplier strafe;

    public PointToAprilTagCommand(
            VisionSubsystem visionSubsystem,
            MecanumDrivetrain mecanumDrivetrain,
            DoubleSupplier forward,
            DoubleSupplier strafe,
            DoubleSupplier turn) {
        this.mecanumDrivetrain = mecanumDrivetrain;
        this.visionSubsystem = visionSubsystem;
        autoAimController = new PIDController(AimParams.AIM_P, 0.0, AimParams.AIM_D);
        this.forward = forward;
        this.strafe = strafe;
        this.turn = turn;
        addRequirements(mecanumDrivetrain);
    }

    @Override
    public void initialize() {
        autoAimController.setPID(AimParams.AIM_P, 0.0, AimParams.AIM_D);
        //visionSubsystem.enableProcessing();
    }

    @Override
    public void execute() {
        Double targetBearing = visionSubsystem.getTargetBearing();
        double turnSpeed = targetBearing != null ? autoTurnSpeed(targetBearing) : turn.getAsDouble();
        mecanumDrivetrain.driveFieldCentric(forward.getAsDouble(),strafe.getAsDouble(), turnSpeed);

        if (AimParams.RESET_AIM_PID) {
            AimParams.RESET_AIM_PID = false;
            autoAimController.setPID(AimParams.AIM_P, 0.0, AimParams.AIM_D);
        }
    }

    private double autoTurnSpeed(double targetBearing) {
        double turnSpeed = -autoAimController.calculate(targetBearing, 0);
        if (Math.abs(targetBearing) <= 2.5) {
            turnSpeed = 0.0;
        } else if (Math.abs(turnSpeed) <= AimParams.MIN_TURN_SPEED) {
            turnSpeed = Math.signum(turnSpeed) * AimParams.MIN_TURN_SPEED;
        }
        return turnSpeed;
    }

    @Override
    public boolean isFinished() {
        return false;
    }

    @Override
    public void end(boolean interrupted) {
        //visionSubsystem.disableProcessing();
    }
}
