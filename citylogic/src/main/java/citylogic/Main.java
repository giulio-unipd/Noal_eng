package citylogic;

import citylogic.engine.SimulationEngine;
import citylogic.model.BuildingType;
import citylogic.observer.StatusLogger;
import citylogic.view.CityDashboard;

import javax.swing.SwingUtilities;

/**
 * Entry point for SimCity Lite Engine.
 * Starts with the minimum viable city on a 100x100 grid:
 * one road segment, infrastructure, and one building per type.
 *
 * FIX: The Dashboard now shows the interactive 100×100 city grid in its
 * CENTER panel. The user can click (or drag) any cell to place the
 * building type currently selected in the "Place:" combo box.
 * The pre-placed buildings below are still useful as a starter city;
 * they will appear immediately on the grid when the window opens.
 */
public class Main {

    public static void main(String[] args) {
        // Startup city uses a 20x20 grid with initial budget set to 15000.
        SimulationEngine engine = new SimulationEngine(20, 20, 15000.0);
        // Auto-build is enabled by default for interactive app startup.
        engine.setAutoConstructEnabled(true);
        StatusLogger logger = engine.getStatusLogger();

        SwingUtilities.invokeLater(() -> {
            try {
                CityDashboard dashboard = new CityDashboard(logger, engine);
                engine.getCityState().registerObserver(dashboard);
                dashboard.setDefaultCloseOperation(javax.swing.JFrame.EXIT_ON_CLOSE);

                // Minimal road segment (row 1, cols 0-5)

                // Infrastructure adjacent to road (row 0)
        

                // One building of each main type (row 2, adjacent to road)
                // Two commercial and two industrial ensure the fire event always has burnable targets
                

                //Set initial population of 2 inhabitants
                engine.getCityState().updatePopulation(0);
                engine.getCityState().notifyObservers();

                // setVisible is called AFTER all buildings are placed so the
                // grid renders the starter city correctly on the very first paint.
                dashboard.setVisible(true);

                System.out.println("Minimal city ready. Use the Dashboard grid to expand and simulate.");
            } catch (Exception ex) {
                System.err.println("Startup error: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
    }
}
