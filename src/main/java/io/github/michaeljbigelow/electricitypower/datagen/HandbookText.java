package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.handbook.Handbook;
import java.util.function.BiConsumer;

/**
 * The English text of the {@link Handbook}. A page has room for about 14 lines of 20 letters, and what does not fit goes on on
 * the next page. {@code %s} is a number from the settings, and {@code %%} is a percent sign.
 */
final class HandbookText {
    private final BiConsumer<String, String> output;

    private HandbookText(BiConsumer<String, String> output) {
        this.output = output;
    }

    static void addTo(BiConsumer<String, String> output) {
        new HandbookText(output).addAll();
    }

    private void addAll() {
        output.accept(Handbook.INTRO_KEY, "Click a chapter:");
        output.accept(Handbook.CONTENTS_KEY, "Contents");
        output.accept(Handbook.ANY_NUMBER_KEY, "any number of");
        output.accept(Handbook.NO_LIMITS_KEY, "\n\nIn this world, power limits are turned off, so nothing is ever overloaded.");

        chapter("start", "First steps");
        titled("first_lamp", "Your first lamp", """
                1. Place a Coal Generator and give it coal.

                2. Lead Wires away from it.

                3. Place an Outlet at the end, with its socket facing you.

                4. Put a Lamp in front of the socket. It lights up!

                The recipe book shows how to make everything.""");
        titled("connections", "What plugs in where", """
                In front of an Outlet:
                Lamp, Floor Lamp, TV, VCR, Radio, Computer, Printer, Washing Machine, Microwave Oven

                Directly at a wire:
                Exterior Wall Lamp, Recessed Light and UV Light, Chandelier and Ceiling Fan (top), Electric Fireplace (back or bottom), Charging Station (bottom), Teleporter and Variable Piston (all sides but the top)

                Everything connected by wires is one circuit and shares its power.""");
        titled("watts", "Watts and overload", """
                Generators supply watts, and appliances use them. A burning Coal Generator supplies %s W, and a Lamp uses %s W.

                If a circuit needs more than it gets, it is overloaded: everything in it stops, and its Outlets show a red light.

                Then remove something, add a generator, or split the circuit in two.%s""");
        titled("markers", "Square markers", """
                A square on the side of a block shows where power gets through.

                No outline:
                both ways
                Black outline:
                power goes in
                White outline:
                power comes out

                The Config Tool changes them.""");

        chapter("supply", "Making power");
        topic("coal_generator", """
                Burns coal, charcoal or coal blocks, and supplies %s W.

                Click it with coal to add fuel, or with anything else to open it. Power comes out on all sides.""");
        topic("small_wind_turbine", """
                Supplies %s W day and night without fuel, and %s W during a thunderstorm.

                Power comes out at the bottom, so put it on a wire or an Outlet. If the blades stand still, it is not connected.""");
        topic("large_wind_turbine", """
                Two blocks tall, and twice as strong as the small one: %s W day and night, and %s W during a thunderstorm.

                Power comes out at the bottom, so put it on a wire or an Outlet. If the blades stand still, it is not connected.""");
        topic("solar_panel", """
                Supplies %s W while the sun shines on it. It needs a free sky above it. Glass is fine.

                Power comes out at the bottom, and only into a wire.

                A Power Bank keeps the lights on at night.""");
        topic("portable_reactor", """
                Supplies %s W without fuel. Right-click it to turn it on and off.

                Power comes out on all sides but the front.

                Careful! While it runs, it hurts every player within %s blocks. Walls and normal armor do not help. Step back, or wear a Hazmat Suit.""");
        titled("hazmat_suit", "Hazmat Suit", """
                Wear all four parts to work at a running Portable Reactor without getting hurt.

                Every part that is missing lets a quarter of the damage through.

                The suit wears out within %s blocks of the reactor. It lasts %s minutes there. Repair it with slimeballs in an anvil, or in a Washing Machine.""");
        topic("power_bank", """
                Stores the power that nobody uses, and gives it back when the generators are too weak or stop.

                It charges and supplies up to %s W, and holds %s watt-minutes.

                Connect it anywhere in a circuit, on any side but the front. If you break it, the stored power is lost.""");
        topic("energy_converter", """
                Exchanges power with other mods that use FE, the energy of NeoForge. 1 W is worth %s FE per tick.

                The side with "FE" is for other mods. Wires go to the other five.

                Right-click it to choose the direction. It either makes FE of the power that nobody uses, or it makes power when the generators are too weak.

                It converts up to %s W. If you break it, the FE in it is lost.""");
        topic("creative_power_source", """
                Supplies as much power as you want, on all sides. It is only for creative mode and has no recipe.""");

        chapter("wiring", "Wires and tools");
        titled("wires", "Wires", """
                A Wire connects two opposite sides, a Corner Wire two sides next to each other, and a Wire Junction all six.

                Power flows both ways. A new wire connects to the blocks around it by itself.

                A Wire and a Corner Wire can be crafted into each other.""");
        topic("wire_tool", """
                Builds a whole line at once. Right-click the first block, then the second one.

                You see the line before you build it: green if it works, red if not. It uses the wires in your inventory.

                Press Esc to start over, or sneak and right-click.""");
        topic("wrench", """
                Right-click a wire, a Booster, a Redstone Relay or a wired block to turn it. Sneak to turn it the other way.

                On a Redstone Converter, it opens the settings.""");
        topic("config_tool", """
                Right-click a full block to choose what its sides do: nothing, input, output or both.

                You see the block unwrapped, as if it was a paper box. Click a side to change it, or right-click to go back.

                Gray sides are needed for something else, like the socket of an Outlet.

                A light with an input and an output passes power on to the next one.""");
        topic("outlet", """
                Powers the one lamp or machine in front of its socket.

                Power goes in at the other five sides and also passes on through them, so Outlets can stand in a row.

                Green light: all is well
                Red light: overloaded
                Dark: no power

                Right-click it with empty hands to see the watts of its circuit.""");
        topic("booster", """
                Power crosses %s wires. Behind a Booster, it can go that far again.

                It works in one direction: from the black outline to the white one. Sneak and right-click it with the Wrench to swap them.""");
        titled("wired_blocks", "Wired blocks", """
                Hide your wires in the wall! Craft a building block together with a Wire, Corner Wire, Wire Junction, Outlet, Switch or Doorbell.

                The result looks like the block and works like the part inside. It counts as a wire for lamps that hang at one.

                They have their own tab in the creative inventory.""");
        topic("paintbrush", """
                Changes what a wired block looks like. It also works on Outlets, Switches and Doorbells.

                Sneak and right-click to choose a look, then right-click the blocks. It costs nothing, and the power stays on.""");

        chapter("control", "Switching power");
        topic("switch", """
                Right-click it to connect or cut a line.

                Power gets through on all sides but the front.

                To place something against it, sneak.""");
        topic("dimmer_switch", """
                Right-click it and turn the dial to let only a part of the power through.

                Lights get darker, Ceiling Fans slower and Electric Fireplaces cooler, and they use fewer watts.

                Machines, the TV, the VCR, the Radio, the Computer and the Printer cannot be dimmed. They only stop at 0%%.""");
        topic("automatic_timer", """
                Turns power on and off at two times of the day. Right-click it to set them.

                A new one is on from 6 PM to 6 AM, just right for lights at night.

                Power gets through on all sides but the front.""");
        topic("daylight_sensor", """
                Lets power through while it sees sunlight. Right-click it to turn that around, so that power flows at night.

                Wires connect only on its left and right. It needs a free sky above it. Glass is fine.""");
        topic("motion_sensor", """
                Lets power through when something moves in front of it: a player, a mob or an object. It cannot see through walls, but through glass.

                It needs power at its back. While it is on, power flows through the other four sides. Nothing connects at the front.

                Right-click it to choose how long it stays on, and how far it sees: up to %s blocks forward, and %s up and down. It uses %s W for each of these blocks.""");
        topic("power_meter", """
                Shows how many watts flow through it to everything behind it.

                Put it into a line. It connects to two wires, on any side but the front. If the circuit is overloaded, it says so.""");

        chapter("lights", "Lights");
        topic("lamp", """
                Lights up a whole room. It needs an Outlet with the socket facing it, and uses %s W.

                Behind a Dimmer Switch it gets darker, like all lights.""");
        topic("floor_lamp", """
                A Lamp on a pole, two blocks tall. The socket of the Outlet has to face the lower block.

                It uses %s W.""");
        topic("chandelier", """
                Hangs from the ceiling and lights up a whole room.

                It takes power at the top, and only from a wire or a wired block. It uses %s W.""");
        topic("exterior_wall_lamp", """
                A lantern for the outside of a house. It needs no Outlet.

                Its back takes power from a wire, a wired block or anything else that gives power. It turns there by itself, and uses %s W.""");
        topic("recessed_light", """
                A light that is a part of the ceiling. It lights up the room below, and uses %s W.

                Power goes in and out on all sides but the bottom, so several of them can be next to each other without a wire.

                Each one on the way counts like a wire for the range.""");
        topic("uv_light", """
                The crop directly below it grows twice as fast.

                It takes power at the top, from a wire or a wired block, and uses %s W. For a row of crops, run Wire Junctions above the lights.

                It is too weak to replace daylight. In the dark, crops also need a Lamp or a torch.""");

        chapter("home", "Around the house");
        topic("doorbell", """
                Rings when somebody presses the button at its front. You can hear it in the whole house, up to 32 blocks away.

                It takes power at the top or the bottom, and uses %s W. The ring around the button shines while it has power.

                Sneak and right-click to choose one of four chimes. To hide it in the wall, paint it with the Paintbrush.""");
        topic("ceiling_fan", """
                Turns faster the more power it gets. Set the speed with a Dimmer Switch.

                It takes power at the top, and only from a wire or a wired block. It uses %s W at full speed.

                The blades need a block of space around it.""");
        topic("electric_fireplace", """
                Gives light and heat, more of both with more power. It melts snow and ice in front of it, and nothing can burn down.

                It takes power at the back or the bottom, and only from a wire or a wired block. It uses %s W at full power.

                Right-click it to choose the look of the fire.""");
        topic("vintage_tv", """
                Shows old movies on ten channels. Right-click it for the next channel. After the last one, it turns off.

                The Outlet goes behind it, with the socket facing it. It uses %s W.""");
        topic("vcr", """
                Shows cartoons on a Vintage TV. Place it on top of the TV, or directly on its left or right. It does not work anywhere else.

                The TV has to be on. It shows the tape instead of its channel.

                Select a VHS Tape in the hotbar and right-click the VCR to put it in. Right-click again without a tape to take it out.

                The VCR needs an Outlet of its own behind it, with the socket facing it. It uses %s W.""");
        titled("vhs_tapes", "VHS Tapes", """
                Each of the ten tapes has a scene from another cartoon. The color of its label is the dye that you need to make it.

                A tape plays again and again.""");
        topic("vintage_radio", """
                Plays recordings from the 1920s on ten channels. Right-click it for the next channel. After the last one, it turns off.

                The Outlet goes behind it, with the socket facing it. It uses %s W.""");
        topic("computer", """
                Right-click it to look at its screen. The power button is at the lower right. Click an icon to open a program.

                Weather shows the weather at this place. Paint has a canvas as big as a map, with three tips and ten colors. The painting stays in the Computer.

                The Outlet goes behind it, with the socket facing it. It uses %s W while it is on.""");
        topic("printer", """
                Prints the painting of a Computer onto an Empty Map. Place it directly on the left or right of the Computer. Between two Computers, it prints for both.

                Right-click it with Empty Maps to put them in, up to 64. Right-click it with anything else to look inside.

                Then press Print in the Paint program. The map comes out at the front.

                The Printer needs an Outlet of its own behind it, with the socket facing it. It uses %s W while it prints.""");
        titled("washing_machine", "Washing Machine", """
                Repairs armor. Put in a damaged piece and a Washing Detergent, and press Start.

                The Outlet goes behind it, with the socket facing the machine. It uses %s W while it washes.""");
        titled("microwave", "Microwave Oven", """
                Cooks food twice as fast as a furnace. It also turns Rotten Flesh into Zombie Jerky.

                The socket of an Outlet has to face it, on any side but the door. It uses %s W while it cooks.""");
        titled("charging_station", "Charging Station and Flashlight", """
                The Charging Station stands on a wire, an Outlet or a generator and charges a Flashlight, a Navigation Tablet or a robot. It uses %s W.

                Right-click with the Flashlight to turn it on. It shines while you hold it in your main hand, for 10 minutes on a full battery.""");
        topic("navigation_tablet", """
                Select it in the hotbar and right-click to see a map of the land around you. You are the arrow in the middle, and north is at the top. In the Nether, the map shows the caves around you.

                The battery lasts for 10 minutes and is only used while the map is open. Its charge is at the top of the dialog. Put the tablet into a Charging Station when it is low.""");
        topic("teleporter", """
                Stand on it and press the key to sneak, and you are on another Teleporter, no matter how far away. It also works between dimensions.

                Sneak and right-click it to choose the destination. Its coordinates tell you which one is which, and you can give each one a name.

                It uses %s W. The circle is blue if that is enough, and otherwise red. You can arrive at one without power, but not leave.

                Power gets in on all sides but the top.""");
        topic("variable_piston", """
                It pushes like a Piston, but up to 5 blocks far, and as fast or as slowly as you like. With power, it extends. Without, it goes back.

                Sneak and right-click it to choose how far it extends and how fast it is in each direction.

                The dialog also has a switch that makes it sticky. Then it is green in front and pulls the block back that is there. Otherwise, what it pushed stays there.

                It uses %s W. Power gets in on all sides but the one that pushes.

                It pushes 12 blocks at most. If something is in the way, it waits.""");
        topic("robot_lawnmower", """
                Place it on your lawn. It cuts the grass on the 20 x 20 blocks around that place. What the plants drop goes into its collector, and so do items on its way.

                Right-click turns it off and on. Sneak and right-click to choose when it works and which plants it cuts, or to empty the collector. Hit it to pick it up.

                When its battery is low, it drives to the nearest Charging Station with power within %s blocks. It also empties its collector there.""");

        topic("robotic_vacuum", """
                Place it in your house. It cleans every floor up to %s blocks away, takes the stairs and never leaves the roof. It cannot open doors, so leave them open.

                It collects items that lie around in its dust bin. Sneak and right-click to empty it or to choose when it works.

                It charges like the Robot Lawnmower, so put a Charging Station on the floor. It also empties its dust bin into the station.""");

        chapter("logic", "Redstone and logic");
        topic("redstone_relay", """
                A switch for redstone. Power goes through it only while there is a redstone signal at one of its red sides.

                Use it to turn lamps on with a lever, a button or a pressure plate.""");
        topic("redstone_converter", """
                Turns electricity into a redstone signal, or a redstone signal into electricity.

                Right-click it with the Wrench to choose the sides and the direction.

                The electricity it makes has no watts. It can switch a gate, but not light a lamp. For that, use a Redstone Relay.""");
        titled("gates", "Logic gates", """
                A gate needs power at its back all the time. The signals on its left and right decide whether power comes out at the front.

                AND: both have power
                OR: at least one has power
                NOT: none has power

                The output changes after a tenth of a second.""");

        chapter("examples", "Ideas and help");
        titled("night_lights", "Lights at night", """
                Coal Generator > Daylight Sensor > Exterior Wall Lamps

                Set the sensor to "No sunlight", and the lamps light up every evening. Or use an Automatic Timer to choose the times yourself.""");
        titled("solar_home", "A home without fuel", """
                Solar Panels > Power Bank > Outlets

                By day, the sun runs the house and charges the bank. At night, the bank takes over.

                The panels have to supply more than the house uses by day, or the bank never charges.""");
        titled("lever_lamp", "A lamp with a lever", """
                Coal Generator > Redstone Relay > Outlet with a Lamp

                Put a lever at a red side of the relay.

                For two switches at one lamp, lead both to the sides of an AND Gate or an OR Gate.""");
        titled("no_power", "It does not work?", """
                - Red light at the Outlet? The circuit is overloaded.
                - Is the generator burning?
                - Does the socket face the lamp?
                - Do the ends of the wires meet? Turn them with the Wrench.
                - Is a Switch off, or a Booster the wrong way round?
                - Is the line too long? Add a Booster.

                A Power Meter in the line shows whether power arrives.""");
    }

    private void chapter(String id, String title) {
        output.accept(Handbook.chapterKey(id), title);
    }

    private void topic(String id, String text) {
        output.accept(Handbook.topicKey(id), text);
    }

    private void titled(String id, String title, String text) {
        output.accept(Handbook.topicTitleKey(id), title);
        topic(id, text);
    }
}
