import hogwarts.simulation.Simulation;

void main() {
    Simulation simulation = new Simulation(
            10,
            10,
            1,
            7,
            List.of(
                    "Lumos",
                    "Protego",
                    "Accio",
                    "Expelliarmus",
                    "Stupefy",
                    "Expecto Patronum",
                    "Wingardium Leviosa",
                    "Alohomora",
                    "Petrificus Totalus",
                    "Incendio"
            )
    );

    simulation.run();
}
