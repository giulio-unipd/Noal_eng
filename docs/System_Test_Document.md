# System Test Document

## Index

- [System Test Document](#system-test-document)
  - [Test Approach](#test-approach)
  - [Test Cases](#test-cases)
  - [Test Coverage](#test-coverage)
  - [Test Results](#test-results)

## Test Approach

The system test plan was built starting from the project User Stories.
For each User Story, one or more test cases were defined to explicitly verify the related acceptance criteria.
In this way, every functional requirement is traced and validated through concrete test cases, with clearly documented execution steps and expected outcomes.

## Test Cases

| Test ID | Summary | Description |
|---|---|---|
| [TC-01.01] | Create new city with default grid and budget | Objective: verify that the New City command correctly initializes the simulation with default parameters.<br><br>Steps:<br>1. Launch the application<br>2. Execute the "New City" command<br>3. Verify the grid dimensions<br>4. Verify the initial budget value<br>5. Verify that the grid is empty (no buildings present)<br><br>Expected:<br>- Grid dimensions are 20x20<br>- Budget is set to the default value defined in configuration<br>- No cell contains buildings or infrastructure<br>- Tick counter is zero |
| [TC-01.02] | Global metrics and Satisfaction Indices initialized to default values | Objective: verify that all direct metrics and satisfaction indices are correctly initialized when a new city is created.<br><br>Steps:<br>1. Execute the "New City" command<br>2. Read Population, Budget, Pollution values from the dashboard<br>3. Read Jobs, Health, Safety values from the dashboard<br>4. Read the Happiness value from the dashboard<br><br>Expected:<br>- Population = 0<br>- Budget = configured default value<br>- Pollution = 0<br>- Jobs, Health, Safety = 50/100 (default)<br>- Happiness is computed as a derived function of Health and Safety; it is not an independent field<br>- Tick counter = 0 |
| [TC-02.01] | Place a building on an empty cell with sufficient budget | Objective: verify correct placement of a building on an empty cell connected to the road network.<br><br>Steps:<br>1. Create a new city<br>2. Place a Road on a cell<br>3. Place a residential building on a cell adjacent to the road<br>4. Verify the cell status and budget<br><br>Expected:<br>- The building is visible on the grid in the selected cell<br>- The construction cost has been deducted from the budget<br>- The cell is marked as occupied |
| [TC-02.02] | Reject placement on an already occupied cell | Objective: verify that the system rejects placement on an occupied cell.<br><br>Steps:<br>1. Create a new city<br>2. Place a road on a cell<br>3. Attempt to place another building on the same cell<br><br>Expected:<br>- Placement is rejected<br>- An error message is shown indicating the cell is already occupied<br>- The budget is not modified |
| [TC-02.03] | Reject placement without road network connection | Objective: verify that a building (other than Road) cannot be placed if not adjacent to the road network.<br><br>Steps:<br>1. Create a new city<br>2. Attempt to place a residential building on a cell not adjacent to any road<br><br>Expected:<br>- Placement is rejected<br>- An error message related to missing road connection is shown<br>- The budget is not modified |
| [TC-02.04] | Reject placement with insufficient budget | Objective: verify that the system rejects placement when the budget is insufficient.<br><br>Steps:<br>1. Create a new city<br>2. Place buildings until the budget is nearly exhausted<br>3. Attempt to place an additional expensive building<br><br>Expected:<br>- Placement is rejected<br>- An error message related to insufficient budget is shown<br>- The budget is not modified |
| [TC-02.05] | All building types are placeable and visually distinguishable | Objective: verify that every entity type can be placed and is visually distinguishable on the grid.<br><br>Steps:<br>1. Create a new city<br>2. Place a Road<br>3. Place adjacent to the road: Residential, Industrial, Commercial, PowerPlant, Park, WaterTower<br>4. Observe the grid<br><br>Expected:<br>- Every building type is placed correctly<br>- Each type is visually distinguishable from the others on the grid |
| [TC-02.06] | Health penalty for industrial building near residential | Objective: verify that an industrial building placed within 2 cells of a residential building applies a negative modifier to the Health index.<br><br>Steps:<br>1. Create a new city with roads<br>2. Place a residential building<br>3. Place an industrial building at distance ≤ 2 cells from the residential one<br>4. Advance one tick<br>5. Verify the Health index value<br><br>Expected:<br>- The Health index is lower compared to a scenario without industrial proximity<br>- The negative modifier is configurable |
| [TC-03.01] | City State contains all metrics and indices | Objective: verify that the City State object exposes all required fields.<br><br>Steps:<br>1. Create a new city<br>2. Inspect the dashboard for Budget, Population, Pollution<br>3. Inspect Jobs, Health, Safety<br>4. Inspect Happiness<br><br>Expected:<br>- Budget, Population, Pollution are present as direct metrics<br>- Jobs, Health, Safety are present as Satisfaction Indices with values in the range 0-100<br>- Happiness is present as a derived metric |
| [TC-03.02] | Happiness derived from Health and Safety | Objective: verify that Happiness is correctly computed as a function of Health and Safety, and is not an independent field.<br><br>Steps:<br>1. Create a new city<br>2. Place buildings that modify Health and Safety (e.g. Park)<br>3. Advance several ticks<br>4. Verify that Happiness matches the configured formula f(Health, Safety)<br><br>Expected:<br>- Happiness = configured function of Health and Safety<br>- Changing only Health or Safety causes Happiness to change accordingly<br>- Happiness cannot be modified directly |
| [TC-03.03] | Population growth derived from Jobs index | Objective: verify that population growth is computed as a function of the Jobs index.<br><br>Steps:<br>1. Create a new city with roads, PowerPlant, and WaterTower<br>2. Place buildings that increase Jobs (Industrial, Commercial)<br>3. Advance several ticks<br>4. Compare Population growth with the Jobs index value<br><br>Expected:<br>- Population growth per tick matches the configured function g(Jobs)<br>- Without buildings that increase Jobs, population does not grow |
| [TC-03.04] | City State updates via controlled methods | Objective: verify that no building directly modifies City State fields and that all updates go through controlled methods.<br><br>Steps:<br>1. Examine the source code of concrete building classes<br>2. Verify that no building directly accesses CityState fields<br>3. Verify that all updates occur only through setter/update methods<br><br>Expected:<br>- All City State updates use public methods exposed by the interface<br>- No building stores global city data internally |
| [TC-04.01] | Factory creates all building types | Objective: verify that BuildingFactory correctly instantiates every building type.<br><br>Steps:<br>1. Invoke BuildingFactory.createBuilding() for each BuildingType: RESIDENTIAL, INDUSTRIAL, COMMERCIAL, POWER_PLANT, PARK, ROAD, WATER_TOWER<br>2. Verify the concrete type of the returned object<br><br>Expected:<br>- For each BuildingType the factory returns the correct concrete instance (ResidentialBuilding, IndustrialBuilding, etc.)<br>- The returned type is always a subtype of Building |
| [TC-04.02] | Engine decoupled from concrete building types | Objective: verify that SimulationEngine never directly references concrete Building classes.<br><br>Steps:<br>1. Examine the source code of SimulationEngine<br>2. Search for references to concrete classes (ResidentialBuilding, IndustrialBuilding, etc.)<br>3. Verify that the engine uses only the abstract Building interface/class<br><br>Expected:<br>- SimulationEngine does not import or reference any concrete Building type<br>- All interactions occur through the Building abstraction |
| [TC-04.03] | New building type added without modifying the engine | Objective: verify that adding a new building type requires no changes to the engine code.<br><br>Steps:<br>1. Create a new building class (e.g. Hospital) that extends Building<br>2. Register the new type in BuildingFactory<br>3. Verify that SimulationEngine handles the new type without modifications<br><br>Expected:<br>- The new building can be placed and participates in the simulation<br>- No engine file was modified (Open/Closed Principle) |
| [TC-05.01] | Advance one tick with metrics update | Objective: verify that the Next Tick command correctly updates all metrics.<br><br>Steps:<br>1. Create a new city with roads, a PowerPlant, and an Industrial building<br>2. Record Budget, Population, Pollution, Jobs, Health, Safety, Happiness values<br>3. Press "Next Tick"<br>4. Compare new values with the previous ones<br><br>Expected:<br>- Budget has changed according to the Industrial building's effects<br>- Pollution has increased<br>- Jobs has increased<br>- Happiness and Population growth are recomputed from the updated indices<br>- Tick counter is incremented by 1 |
| [TC-05.02] | Deterministic update order within a tick | Objective: verify that the update order during a tick is deterministic and documented.<br><br>Steps:<br>1. Create a city with multiple building types and an active policy<br>2. Advance one tick<br>3. Verify in the event log that the sequence is: (1) building effects, (2) policy, (3) derived metrics, (4) spatial rules, (5) observer notification<br><br>Expected:<br>- The update order matches the sequence documented in the design document<br>- Repeated executions with the same state produce the same result |
| [TC-05.03] | Observer notified after complete tick update | Objective: verify that the dashboard and logger are notified only after the City State is fully updated.<br><br>Steps:<br>1. Create a city with buildings<br>2. Advance one tick<br>3. Verify that the dashboard shows final values (not intermediate ones)<br>4. Verify that the event log contains the correct deltas<br><br>Expected:<br>- The dashboard reflects the final state of the tick<br>- The event log contains all deltas for Budget, Population, Pollution, Happiness, and all indices |
| [TC-06.01] | Population growth blocked without PowerPlant in radius | Objective: verify that a residential building does not contribute to population growth if no PowerPlant exists within the configured radius.<br><br>Steps:<br>1. Create a new city with roads<br>2. Place a residential building<br>3. Do not place any PowerPlant (or place one beyond the 3-cell radius)<br>4. Advance several ticks<br><br>Expected:<br>- Population does not grow<br>- The event log records a rule violation with cell coordinates and the violated rule type |
| [TC-06.02] | Population growth blocked with insufficient resources | Objective: verify that population growth is blocked when electricity or water supply is insufficient.<br><br>Steps:<br>1. Create a city with roads, a PowerPlant, and many residential buildings that exceed resource capacity<br>2. Do not place a WaterTower (or place too few)<br>3. Advance several ticks<br><br>Expected:<br>- Population does not grow for residential buildings with insufficient resources<br>- The event log records resource deficits with the affected cells |
| [TC-06.03] | Configurable proximity radius | Objective: verify that the proximity radius for spatial checks is configurable.<br><br>Steps:<br>1. Set the PowerPlant proximity radius to 5 cells (default: 3)<br>2. Place a PowerPlant 4 cells from a residential building<br>3. Advance one tick<br><br>Expected:<br>- With radius 5 the residential building contributes to population growth<br>- With radius 3 (default) it would not have contributed |
| [TC-07.01] | Activate Industrial Expansion policy | Objective: verify the effects of the Industrial Expansion policy on indices and metrics.<br><br>Steps:<br>1. Create a city with mixed buildings (Industrial, Residential, Park)<br>2. Activate the "Industrial Expansion" policy<br>3. Advance several ticks<br>4. Record Jobs, Budget, Pollution<br><br>Expected:<br>- Jobs and Budget are boosted compared to a no-policy scenario<br>- Pollution is higher compared to a no-policy scenario<br>- The active policy is visible in the dashboard |
| [TC-07.02] | Activate Environmental Tax policy | Objective: verify the effects of the Environmental Tax policy on indices and metrics.<br><br>Steps:<br>1. Create a city with mixed buildings<br>2. Activate the "Environmental Tax" policy<br>3. Advance several ticks<br>4. Record Health, Safety, Pollution, Budget<br><br>Expected:<br>- Health and Safety are boosted<br>- Pollution is reduced<br>- Budget is penalised<br>- The active policy is visible in the dashboard |
| [TC-07.03] | Change policy at runtime | Objective: verify that the policy can be changed at runtime and that effects are visible from the next tick.<br><br>Steps:<br>1. Create a city with buildings and activate Industrial Expansion<br>2. Advance 3 ticks, record metrics<br>3. Change policy to Environmental Tax<br>4. Advance 3 ticks, record metrics<br><br>Expected:<br>- Only one policy is active at a time<br>- The policy change is effective from the next tick<br>- Metrics reflect the new policy after the change<br>- The dashboard shows the currently active policy |
| [TC-07.04] | Engine depends only on the CityPolicy interface | Objective: verify that the engine depends only on the CityPolicy interface and not on concrete policy classes.<br><br>Steps:<br>1. Examine the source code of SimulationEngine<br>2. Verify there are no imports or references to IndustrialExpansionPolicy or EnvironmentalTaxPolicy<br>3. Create a new test policy implementing CityPolicy<br>4. Activate it in the engine<br><br>Expected:<br>- SimulationEngine does not reference concrete policy classes<br>- A new policy works without modifying the engine (Open/Closed Principle) |
| [TC-08.01] | Dashboard displays all metrics and indices in real time | Objective: verify that the dashboard displays all required data.<br><br>Steps:<br>1. Create a new city<br>2. Verify the presence of: Budget, Population, Pollution<br>3. Verify the presence of: Jobs, Health, Safety<br>4. Verify the presence of: Happiness<br>5. Verify the active policy is shown in the header<br><br>Expected:<br>- All 7 values (Budget, Population, Pollution, Jobs, Health, Safety, Happiness) are visible<br>- The active policy is shown in the dashboard header |
| [TC-08.02] | Dashboard updates after tick and user actions | Objective: verify that the dashboard updates automatically after every tick and every place/demolish action.<br><br>Steps:<br>1. Create a city, record dashboard values<br>2. Place a building, verify the budget is immediately updated<br>3. Advance one tick, verify all metrics are updated<br>4. Demolish a building, verify the update<br><br>Expected:<br>- After each action, dashboard values update automatically without manual refresh<br>- Values reflect the current City State |
| [TC-08.03] | Historical chart of metrics per tick | Objective: verify the presence and correctness of the historical metrics chart.<br><br>Steps:<br>1. Create a city with buildings<br>2. Advance 10 ticks<br>3. Observe the historical chart in the dashboard<br><br>Expected:<br>- A chart showing the historical trend of each metric and index over time is present<br>- Data matches the actual values recorded at each tick |
| [TC-09.01] | Log records metric and index deltas for every tick | Objective: verify that the event log records deltas for all metrics and indices after every tick.<br><br>Steps:<br>1. Create a city with buildings<br>2. Advance one tick<br>3. Read the event log in the dashboard panel<br><br>Expected:<br>- The event log contains deltas for: Budget, Population, Pollution, Happiness<br>- The event log contains deltas for: Jobs, Health, Safety<br>- Delta values correspond to the actual changes |
| [TC-09.02] | Log records spatial rule violations | Objective: verify that spatial and resource rule violations are recorded in the log with coordinates and type.<br><br>Steps:<br>1. Create a city with a residential building and no PowerPlant in radius<br>2. Advance one tick<br>3. Read the event log<br><br>Expected:<br>- The event log contains an entry with the affected cell coordinates<br>- The violated rule type is indicated (e.g. "no power plant in radius") |
| [TC-09.03] | Log records policy changes | Objective: verify that the log records policy changes with old and new policy names.<br><br>Steps:<br>1. Create a city with Industrial Expansion policy active<br>2. Change policy to Environmental Tax<br>3. Read the event log<br><br>Expected:<br>- The event log contains an entry reporting the name of the previous policy and the newly activated policy |
| [TC-09.04] | Logger implemented as Observer | Objective: verify that StatusLogger is implemented as an Observer of the City State.<br><br>Steps:<br>1. Examine the source code of StatusLogger<br>2. Verify it implements CityStateObserver<br>3. Verify it has no direct coupling with SimulationEngine<br><br>Expected:<br>- StatusLogger implements CityStateObserver<br>- No import or direct dependency on SimulationEngine |
| [TC-09.05] | Log browsable for previous ticks | Objective: verify that the log is navigable and consultable for past ticks.<br><br>Steps:<br>1. Create a city and advance 5 ticks<br>2. In the log panel, navigate to previous ticks (1, 2, 3, 4)<br><br>Expected:<br>- Log entries for each past tick can be viewed<br>- Each tick shows its own separate entries |
| [TC-10.01] | Save City State to JSON file | Objective: verify that the Save City command correctly serialises the complete state.<br><br>Steps:<br>1. Create a city with buildings, advance 5 ticks, activate a policy<br>2. Execute the "Save City" command<br>3. Open the generated JSON file and verify its content<br><br>Expected:<br>- The JSON file contains: full grid (cell positions and entity types), Budget, Population, Pollution, Jobs, Health, Safety, tick number, active policy name<br>- A confirmation message is shown after saving |
| [TC-10.02] | Error during save | Objective: verify error handling when saving fails.<br><br>Steps:<br>1. Create a city with data<br>2. Attempt to save to an invalid or write-protected path<br><br>Expected:<br>- The save fails without crashing<br>- A clear error message is shown to the user |
| [TC-10.03] | Saved file reloadable without data loss | Objective: verify that a saved file can be deserialised without data loss.<br><br>Steps:<br>1. Create a city, place various buildings, advance 10 ticks<br>2. Save the state<br>3. Load the state from the saved file<br>4. Compare all metrics, indices, grid, and policy with pre-save values<br><br>Expected:<br>- All values (metrics, indices, grid, tick, policy) are identical before and after the save/load cycle<br>- No data is lost |
| [TC-11.01] | Load City State from JSON file | Objective: verify that the Load City command correctly restores the complete state.<br><br>Steps:<br>1. Save a city with buildings, metrics, and a configured policy<br>2. Create a new city (clean state)<br>3. Execute the "Load City" command and select the saved file<br>4. Verify grid, metrics, indices, tick, and policy<br><br>Expected:<br>- The grid, global metrics, Satisfaction Indices, tick number, and active policy are restored exactly as saved<br>- The dashboard reflects the restored state<br>- The simulation can proceed from the next tick |
| [TC-11.02] | Error handling for missing or malformed file | Objective: verify error handling when the file is missing or malformed.<br><br>Steps:<br>1. Attempt to load a non-existent file<br>2. Attempt to load a malformed JSON file (invalid syntax)<br><br>Expected:<br>- In both cases a clear error message is shown<br>- The current simulation state is not modified<br>- The application does not crash |
| [TC-12.01] | Demolish building with budget refund | Objective: verify building demolition with partial refund of construction cost.<br><br>Steps:<br>1. Create a city with roads and a building (e.g. Residential)<br>2. Record the current budget<br>3. Select the occupied cell and execute the Demolish command<br>4. Verify budget and cell status<br><br>Expected:<br>- The building is removed from the grid<br>- The cell returns to empty status and is available for new construction<br>- The budget is increased by a configurable percentage of the original construction cost |
| [TC-12.02] | Metrics recalculated after demolition | Objective: verify that metrics and indices are recalculated after a demolition.<br><br>Steps:<br>1. Create a city with a Park (which increases Health and Safety)<br>2. Advance one tick, record Health and Safety<br>3. Demolish the Park<br>4. Advance one tick, record Health and Safety<br><br>Expected:<br>- After demolition, at the next tick Health and Safety no longer receive the Park's contribution<br>- The City State correctly reflects the absence of the building |
| [TC-12.03] | Demolishing infrastructure triggers rule violations | Objective: verify that demolishing a critical infrastructure generates spatial rule violations.<br><br>Steps:<br>1. Create a city with a PowerPlant and residential buildings within radius<br>2. Verify that population grows normally<br>3. Demolish the PowerPlant<br>4. Advance one tick<br><br>Expected:<br>- Residential buildings in the former PowerPlant radius no longer contribute to population growth<br>- The event log records rule violations for the affected cells |
| [TC-13.01] | Resource production tracking (electricity and water) | Objective: verify that PowerPlant and WaterTower produce resources correctly.<br><br>Steps:<br>1. Create a new city with roads<br>2. Place a PowerPlant and a WaterTower<br>3. Advance one tick<br>4. Verify electricity and water levels in the dashboard<br><br>Expected:<br>- Electricity has increased by the defined amount for PowerPlant<br>- Water has increased by the defined amount for WaterTower<br>- Levels are visible in the dashboard |
| [TC-13.02] | Resource consumption by buildings | Objective: verify that residential, commercial, and industrial buildings consume electricity and water.<br><br>Steps:<br>1. Create a city with PowerPlant, WaterTower, and various buildings (Residential, Commercial, Industrial)<br>2. Advance one tick<br>3. Verify the net balance of electricity and water<br><br>Expected:<br>- Each building type consumes the defined amount of electricity and water per tick<br>- The net balance (production - consumption) is computed correctly |
| [TC-13.04] | Resource levels visible in the dashboard | Objective: verify that electricity and water are displayed in the dashboard.<br><br>Steps:<br>1. Create a city with PowerPlant and WaterTower<br>2. Observe the dashboard<br><br>Expected:<br>- Electricity and water levels are visible in the dashboard<br>- They update automatically after each tick |
| [TC-14.01] | Fire event removes buildings and reduces budget | Objective: verify that the Fire event removes buildings from the grid and reduces the budget.<br><br>Steps:<br>1. Create a city with multiple buildings<br>2. Set the Fire probability to 100% (for deterministic testing)<br>3. Advance one tick<br><br>Expected:<br>- One or more buildings are removed from the grid<br>- The budget is reduced<br>- The event is recorded in the event log with its effects on metrics and indices |
| [TC-14.02] | Heatwave event doubles electricity consumption | Objective: verify that the Heatwave event doubles electricity consumption for the configured duration.<br><br>Steps:<br>1. Create a city with buildings and a PowerPlant, record electricity consumption<br>2. Set the Heatwave probability to 100%<br>3. Advance one tick<br>4. Verify electricity consumption<br>5. Advance ticks until the event expires<br><br>Expected:<br>- Electricity consumption of all buildings is doubled during the event<br>- The effect lasts the configured number of ticks<br>- After expiry consumption returns to normal<br>- Correct interaction with the resource system (US-13) |
| [TC-14.03] | Economic Crash event and its effects | Objective: verify the effects of the Economic Crash event on metrics.<br><br>Steps:<br>1. Create a city with a stable economy<br>2. Set the Economic Crash probability to 100%<br>3. Advance one tick<br>4. Verify metrics<br><br>Expected:<br>- Metrics are modified according to the defined effects of Economic Crash<br>- The event is recorded in the event log with details |
| [TC-14.05] | Events recorded in the event log | Objective: verify that all random events are recorded in the log.<br><br>Steps:<br>1. Trigger each event type (Fire, Heatwave, Economic Crash)<br>2. Verify the event log after each event<br><br>Expected:<br>- Each event is recorded with type and effects on metrics and indices<br>- Entries are browsable in the log panel |
| [TC-15.01] | Building effects on Satisfaction Indices | Objective: verify that each building type correctly modifies the Satisfaction Indices.<br><br>Steps:<br>1. Create a city with roads and a PowerPlant<br>2. Place only one Industrial building, advance one tick, record Jobs and Health<br>3. Repeat with Park (Health, Safety) and Commercial (Jobs, Health)<br><br>Expected:<br>- Industrial: Jobs increases, Health decreases<br>- Park: Health increases, Safety increases<br>- Commercial: Jobs increases, Health increases<br>- Deltas correspond to configured values |
| [TC-15.02] | Policy modifies index weights | Objective: verify that each policy modifies the Satisfaction Index weights as specified.<br><br>Steps:<br>1. Create identical cities (same buildings) in two sessions<br>2. Session A: activate Industrial Expansion, advance 5 ticks<br>3. Session B: activate Environmental Tax, advance 5 ticks<br>4. Compare Jobs, Health, Safety<br><br>Expected:<br>- With Industrial Expansion: Jobs is higher than with Environmental Tax<br>- With Environmental Tax: Health and Safety are higher than with Industrial Expansion<br>- Differences correspond to the modifiers defined for each policy |
| [TC-15.03] | End-to-end causal chain: buildings → indices → derived metrics | Objective: verify the complete causal chain from buildings and policy to Happiness and Population growth.<br><br>Steps:<br>1. Create a city with roads, PowerPlant, WaterTower<br>2. Place 3 Parks (increase Health and Safety)<br>3. Activate Environmental Tax (boosts Health and Safety)<br>4. Advance 5 ticks<br>5. Record Health, Safety, Happiness, Jobs, Population<br><br>Expected:<br>- Health and Safety are high due to Parks + policy<br>- Happiness = f(Health, Safety) matches the formula<br>- Population growth = g(Jobs) matches the formula<br>- Changing buildings or policy causes indices and derived metrics to change consistently |
| [TC-15.04] | Indices stay within range 0-100 | Objective: verify that Satisfaction Indices always remain within the range 0-100.<br><br>Steps:<br>1. Create a city with many Parks (to push Health and Safety towards 100)<br>2. Advance many ticks<br>3. Create a city with many Industrial buildings (to push Health towards 0)<br>4. Advance many ticks<br><br>Expected:<br>- No index exceeds 100 or falls below 0<br>- Values are clamped at the range boundaries |

## Test Coverage

| User Story | Title | Test coverage |
|---|---|---|
| **US-01** | Initialize a New City Simulation | TC-01.01, TC-01.02 |
| **US-02** | Place Buildings and Infrastructure on the Grid | TC-02.01, TC-02.02, TC-02.03, TC-02.04, TC-02.05, TC-02.06 |
| **US-03** | Maintain a Global City State | TC-03.01, TC-03.02, TC-03.03, TC-03.04 |
| **US-04** | Create Buildings via Factory Pattern | TC-04.01, TC-04.02, TC-04.03 |
| **US-05** | Advance the Simulation with a Tick | TC-05.01, TC-05.02, TC-05.03 |
| **US-06** | Enforce Spatial Growth and Resource Rules | TC-06.01, TC-06.02, TC-06.03 |
| **US-07** | Activate City Policies (Strategy Pattern) | TC-07.01, TC-07.02, TC-07.03, TC-07.04 |
| **US-08** | View Real-Time Dashboard | TC-08.01, TC-08.02, TC-08.03 |
| **US-09** | View Simulation Event Log | TC-09.01, TC-09.02, TC-09.03, TC-09.04, TC-09.05 |
| **US-10** | Save City State to File | TC-10.01, TC-10.02, TC-10.03 |
| **US-11** | Load City State from File | TC-11.01, TC-11.02 |
| **US-12** | Demolish Buildings | TC-12.01, TC-12.02, TC-12.03 |
| **US-13** | Manage City Resources (Electricity and Water) | TC-13.01, TC-13.02, TC-13.04 |
| **US-14** | Dynamic Random Events | TC-14.01, TC-14.02, TC-14.03, TC-14.05 |
| **US-15** | Citizen Satisfaction Indices Model | TC-15.01, TC-15.02, TC-15.03, TC-15.04 |


## Test Results

| Test ID | Result |
|---|---|
| [TC-01.01] | PASS |
| [TC-01.02] | PASS |
| [TC-02.01] | PASS |
| [TC-02.02] | PASS |
| [TC-02.03] | PASS |
| [TC-02.04] | PASS |
| [TC-02.05] | PASS |
| [TC-02.06] | PASS |
| [TC-03.01] | PASS |
| [TC-03.02] | PASS |
| [TC-03.03] | PASS |
| [TC-03.04] | PASS |
| [TC-04.01] | PASS |
| [TC-04.02] | PASS |
| [TC-04.03] | PASS |
| [TC-05.01] | PASS |
| [TC-05.02] | PASS |
| [TC-05.03] | PASS |
| [TC-06.01] | PASS |
| [TC-06.02] | PASS |
| [TC-06.03] | PASS |
| [TC-07.01] | PASS |
| [TC-07.02] | PASS |
| [TC-07.03] | PASS |
| [TC-07.04] | PASS |
| [TC-08.01] | PASS |
| [TC-08.02] | PASS |
| [TC-08.03] | PASS |
| [TC-09.01] | PASS |
| [TC-09.02] | PASS |
| [TC-09.03] | PASS |
| [TC-09.04] | PASS |
| [TC-09.05] | PASS |
| [TC-10.01] | PASS |
| [TC-10.02] | PASS |
| [TC-10.03] | PASS |
| [TC-11.01] | PASS |
| [TC-11.02] | PASS |
| [TC-12.01] | PASS |
| [TC-12.02] | PASS |
| [TC-12.03] | PASS |
| [TC-13.01] | PASS |
| [TC-13.02] | PASS |
| [TC-13.04] | PASS |
| [TC-14.01] | PASS |
| [TC-14.02] | PASS |
| [TC-14.03] | PASS |
| [TC-14.05] | PASS |
| [TC-15.01] | PASS |
| [TC-15.02] | PASS |
| [TC-15.03] | PASS |
| [TC-15.04] | PASS |

