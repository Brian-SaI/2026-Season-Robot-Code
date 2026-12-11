package org.firstinspires.ftc.teamcode.teleop;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.seattlesolvers.solverslib.command.CommandOpMode;
import com.seattlesolvers.solverslib.command.button.Trigger;
import com.seattlesolvers.solverslib.gamepad.GamepadEx;
import com.seattlesolvers.solverslib.gamepad.GamepadKeys;

import org.firstinspires.ftc.teamcode.Alliance;
import org.firstinspires.ftc.teamcode.Commands.AutoFlyWheelCommand;
import org.firstinspires.ftc.teamcode.Commands.CommandDrivetrain;
import org.firstinspires.ftc.teamcode.Commands.FlowerDownCommand;
import org.firstinspires.ftc.teamcode.Commands.FlowerUpCommand;
import org.firstinspires.ftc.teamcode.Commands.IntakeCommand;
import org.firstinspires.ftc.teamcode.Commands.OverrideShootCommand;
import org.firstinspires.ftc.teamcode.Commands.ShootCommand;
import org.firstinspires.ftc.teamcode.Commands.OuttakeCommand;
import org.firstinspires.ftc.teamcode.Commands.PointToAprilTagCommand;
import org.firstinspires.ftc.teamcode.Commands.StartFlyWheelCommand;
import org.firstinspires.ftc.teamcode.Commands.IdleFlyWheelCommand;
import org.firstinspires.ftc.teamcode.GobildaIndicatorLight;
import org.firstinspires.ftc.teamcode.Subsystems.FlowerSubsystem;
import org.firstinspires.ftc.teamcode.Subsystems.IndexerSubsystem;
import org.firstinspires.ftc.teamcode.Subsystems.IntakeSubsystem;
import org.firstinspires.ftc.teamcode.Subsystems.LynxController;
import org.firstinspires.ftc.teamcode.Subsystems.MecanumDrivetrain;
import org.firstinspires.ftc.teamcode.Subsystems.ShooterSubsystem;
import org.firstinspires.ftc.teamcode.Subsystems.VisionSubsystem;
import org.firstinspires.ftc.teamcode.pedro.Constants;


@Config
public class RobotContainer extends CommandOpMode {

    @TeleOp(name = "[BLUE] BioBuzz Teleop", group = "Comp")
    public static class BlueTeleop extends RobotContainer {
        public BlueTeleop() {
            super(Alliance.BLUE);
        }
    }

    @TeleOp(name = "[RED] BioBuzz Teleop", group = "Comp")
    public static class RedTeleop extends RobotContainer {
        public RedTeleop() {
            super(Alliance.RED);
        }
    }

    public static double DRIVE_SPEED = 0.9;
    public static double DRIVE_SPEED_FAST = 1.0;
    public static double DRIVE_SPEED_SLOW = 0.3;

    private Alliance alliance;
    // Subsystems
    private Follower follower;
    private IndexerSubsystem indexerSubsystem;

    private MecanumDrivetrain drivetrain;
    private IntakeSubsystem intakeSubsystem;
    private ShooterSubsystem shooterSubsystem;
    private FlowerSubsystem flowerSubsystem;

    private LynxController lynxController;

    // Commands
    private CommandDrivetrain driveCommand;
    private IntakeCommand intakeCommand;

    private ShootCommand shootCommand;
    private OuttakeCommand outtakeCommand;

    private StartFlyWheelCommand startFlyWheelCommand;
    private AutoFlyWheelCommand autoFlyWheelCommand;
    private IdleFlyWheelCommand idleFlyWheelCommand;
    private PointToAprilTagCommand pointToAprilTagCommand;

    private VisionSubsystem visionSubsystem;
    private GobildaIndicatorLight blinky;
    private GobildaIndicatorLight blinky2;


    // Controllers
    private GamepadEx driverController;
    private GamepadEx manipulatorController;
    private long loopStartTime = 0;
    private long startTime = 0;
    private boolean isOneMinute = false;
    private boolean isTwentySeconds = false;



    protected RobotContainer(Alliance alliance) {
        this.alliance = alliance;
    }

    @Override
    public void initialize() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        lynxController = new LynxController(hardwareMap);
        lynxController.enableManualBulkCaching();

        // Driver
        driverController = new GamepadEx(gamepad1);
        // Manipulator
        manipulatorController = new GamepadEx(gamepad2);

        // Subsystems
        follower = Constants.create(hardwareMap);
        intakeSubsystem = new IntakeSubsystem(hardwareMap);
        indexerSubsystem = new IndexerSubsystem(hardwareMap, telemetry);
        visionSubsystem = new VisionSubsystem(hardwareMap, telemetry, alliance, this);
        shooterSubsystem = new ShooterSubsystem(hardwareMap, telemetry, visionSubsystem);
        drivetrain = new MecanumDrivetrain(follower);
        blinky = new GobildaIndicatorLight(hardwareMap, "beacon");
        blinky2 = new GobildaIndicatorLight(hardwareMap, "beacon2");
        flowerSubsystem = new FlowerSubsystem(hardwareMap);


        // Commands
        driveCommand = new CommandDrivetrain(drivetrain,
                () -> driverController.getLeftY()*driveSpeed(),
                () -> -driverController.getLeftX()*driveSpeed(),
                () -> -driverController.getRightX()*driveSpeed());
        pointToAprilTagCommand= new PointToAprilTagCommand(visionSubsystem, drivetrain,
                () -> driverController.getLeftY()*driveSpeed(),
                () -> -driverController.getLeftX()*driveSpeed(),
                () -> -driverController.getRightX()*driveSpeed());


        driverController.getGamepadButton(GamepadKeys.Button.A).whileHeld(pointToAprilTagCommand);

        driverController.getGamepadButton(GamepadKeys.Button.DPAD_LEFT)
                        .whenPressed(() -> drivetrain.setPose(new Pose(0, 0, 0)));

        drivetrain.setDefaultCommand(driveCommand);

        intakeCommand = new IntakeCommand(intakeSubsystem, indexerSubsystem);
        outtakeCommand = new OuttakeCommand(intakeSubsystem, indexerSubsystem);
        startFlyWheelCommand = new StartFlyWheelCommand(shooterSubsystem);
        autoFlyWheelCommand = new AutoFlyWheelCommand(shooterSubsystem);
        idleFlyWheelCommand = new IdleFlyWheelCommand(shooterSubsystem);
        shootCommand = new ShootCommand(shooterSubsystem, indexerSubsystem,telemetry);



        // Intake Commands
        manipulatorController.getGamepadButton(GamepadKeys.Button.SQUARE).whenHeld(intakeCommand);
        manipulatorController.getGamepadButton(GamepadKeys.Button.TRIANGLE).whenHeld(shootCommand);
        manipulatorController.getGamepadButton(GamepadKeys.Button.LEFT_BUMPER).whenHeld(outtakeCommand);
        manipulatorController.getGamepadButton(GamepadKeys.Button.DPAD_UP).whenHeld(new OverrideShootCommand(shooterSubsystem, indexerSubsystem, telemetry));
        manipulatorController.getGamepadButton(GamepadKeys.Button.RIGHT_BUMPER)
                .whenPressed(new FlowerDownCommand (flowerSubsystem))
                .whenReleased(new FlowerUpCommand(flowerSubsystem));
        new Trigger(() -> manipulatorController.getTrigger(GamepadKeys.Trigger.LEFT_TRIGGER) > 0.5)
                .whenActive(startFlyWheelCommand)
                .whenInactive(idleFlyWheelCommand);
        new Trigger(() -> manipulatorController.getTrigger(GamepadKeys.Trigger.RIGHT_TRIGGER) > 0.5)
                .whenActive(autoFlyWheelCommand)
                .whenInactive(idleFlyWheelCommand);
//        manipulatorController.getGamepadButton(GamepadKeys.Button.RIGHT_BUMPER)
//                .whenHeld(startFlyWheelCommand)
//                .whenReleased(stopFlyWheelCommand);
        if (blackboard.containsKey("pose")) {
             Pose pose = (Pose) blackboard.get("pose");
             drivetrain.setPose(pose);
        } else {
            drivetrain.calibratePinpoint();
            drivetrain.setPose(new Pose(0, 0, 0));
        }
    }
    private double driveSpeed(){
        if (driverController.getTrigger(GamepadKeys.Trigger.RIGHT_TRIGGER) >=0.5){
            return DRIVE_SPEED_SLOW;
        }

        if (driverController.getTrigger(GamepadKeys.Trigger.LEFT_TRIGGER) >= 0.5){
            return DRIVE_SPEED_FAST;

        }
        return DRIVE_SPEED;
    }

    @Override
    public void run() {
        logLoopTime();
        lynxController.clearCache();
        super.run(); // runs the CommandScheduler
         Double bearing = visionSubsystem.getTargetBearing();
         if (bearing == null) {
             setBlinky(GobildaIndicatorLight.Color.OFF);
         } else if (bearing <= 5.0 && bearing >= -5.0) {
             if (shooterSubsystem.isFlywheelBrownedOut()) {
                 setBlinky(GobildaIndicatorLight.Color.BLUE);
             } else {
                 setBlinky(GobildaIndicatorLight.Color.GREEN);
             }
         } else {
             if (shooterSubsystem.isFlywheelBrownedOut()) {
                 setBlinky(GobildaIndicatorLight.Color.VIOLET);
             } else {
                 setBlinky(GobildaIndicatorLight.Color.RED);
             }
         }
         telemetry.addData("Heading",drivetrain.getPose().heading());
         telemetry.addData("Pose", drivetrain.getPose());
         telemetry.update();
    }

    @Override
    public void end() {
        blackboard.put("pose", drivetrain.getPose());
    }

    @Override
    public void preRun() {
        startTime = System.currentTimeMillis();
        flowerSubsystem.up();
    }

    private void logLoopTime() {
        long now = System.currentTimeMillis();
        if(loopStartTime > 0) {
            telemetry.addData("loop", now - loopStartTime);
        }
        loopStartTime = now;
        if (now - startTime > 60_000 && ! isOneMinute) {
            isOneMinute = true;
            gamepad1.rumbleBlips(5);
            gamepad2.rumbleBlips(5);
        } else if (now - startTime > 100_000 && ! isTwentySeconds) {
            isTwentySeconds = true;
            gamepad1.rumble(2000);
            gamepad2.rumble(2000);
        }
    }

    private void setBlinky(GobildaIndicatorLight.Color color) {
        blinky.setColor(color);
        blinky2.setColor(color);
    }

}