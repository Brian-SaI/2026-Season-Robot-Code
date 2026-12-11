package org.firstinspires.ftc.teamcode.teleop;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.seattlesolvers.solverslib.command.CommandOpMode;
import com.seattlesolvers.solverslib.gamepad.GamepadEx;
import com.seattlesolvers.solverslib.gamepad.GamepadKeys;

import org.firstinspires.ftc.teamcode.Alliance;
import org.firstinspires.ftc.teamcode.Commands.ShootCommand;
import org.firstinspires.ftc.teamcode.Subsystems.IndexerSubsystem;
import org.firstinspires.ftc.teamcode.Subsystems.IntakeSubsystem;
import org.firstinspires.ftc.teamcode.Subsystems.LynxController;
import org.firstinspires.ftc.teamcode.Subsystems.ShooterSubsystem;
import org.firstinspires.ftc.teamcode.Subsystems.VisionSubsystem;

@TeleOp( name = "Shooter Tuning", group = "Tuning")
//@Disabled
@Config
public class ShooterTuning extends CommandOpMode {

    public static Alliance alliance = Alliance.RED;

    ShooterSubsystem shooterSubsystem;
    VisionSubsystem visionSubsystem;

    IndexerSubsystem indexerSubsystem;

    IntakeSubsystem intakeSubsystem;
    private GamepadEx manipulatorController;

    LynxController lynxController;


    @Override
    public void initialize() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        intakeSubsystem = new IntakeSubsystem(hardwareMap);
        indexerSubsystem = new IndexerSubsystem(hardwareMap, telemetry);
        visionSubsystem = new VisionSubsystem(hardwareMap, telemetry, alliance, this);
        shooterSubsystem = new ShooterSubsystem(hardwareMap, telemetry, visionSubsystem);

        lynxController = new LynxController(hardwareMap);
        lynxController.enableManualBulkCaching();

        manipulatorController = new GamepadEx(gamepad2);
        manipulatorController.getGamepadButton(GamepadKeys.Button.CROSS).whileHeld(
                        new ShootCommand(shooterSubsystem, indexerSubsystem, telemetry)
                );
        telemetry.update();
    }

    @Override
    public void run() {
        lynxController.clearCache();
        super.run(); // runs the CommandScheduler
        telemetry.update();
    }
}
