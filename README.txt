CAMPUS NAVIGATOR - Java, NetBeans
=================================

1. OPEN IT IN NETBEANS (5 minutes)
----------------------------------
 a) File > New Project > Java with Ant > Java Application. Name it CampusNavigator.
    UNTICK "Create Main class". Finish.
 b) In your file explorer, copy the three folders  core, app, gui  from this zip's "src"
    folder into the "src" folder of the NetBeans project.
 c) Copy campus_data.txt into the PROJECT folder (the one that contains "src", not inside "src").
 d) In NetBeans: right-click the project > Clean and Build. There should be no red errors.

2. RUN IT
---------
 Console version : right-click  src/app/Main.java   > Run File.
 Graphical version: right-click src/gui/CampusGUI.java > Run File.
 The program reads campus_data.txt when it starts and SAVES it again when you exit.
 Keep a backup copy of campus_data.txt somewhere safe.

3. WHO OWNS WHAT (working split from the proposal table)
--------------------------------------------------------
 core/Location, Path, PathList, Graph ..... graph and adjacency list (linked lists)   Shan
 core/Routing ............................. BFS (queue) and DFS (stack)                 Shan
 core/HashTable ........................... name -> id, chaining, rehashing             Arham
 core/Sorter .............................. linear search, insertion sort, binary search Arham
 app/Benchmark ............................ speed test 1,000 / 10,000 / 50,000          Arham
 core/IntQueue ............................ circular-array queue                        Daim
 app/Main ................................. console menu                                Daim
 core/IntStack, UndoRecord, UndoStack ..... stack for DFS and for undo                  Dhanesh
 core/FileHandler ......................... load and save the text file                 Dhanesh
 core/Campus .............................. the single door used by the menu and GUI    Owais with Shan
 gui/CampusGUI, gui/MapPanel .............. the screen; it only calls Campus            all (separate layer)
 VIVA_QUESTIONS.txt ....................... 3 viva + 2 exam questions per structure (no answers)

 Rule: the logic is in core. app and gui only call core.Campus. Nothing in core uses
 HashMap, LinkedList, Stack, Queue or ArrayList. Arrays and our own nodes only.

4. TIME COMPLEXITY (V = places, E = paths, n = records)
-------------------------------------------------------
 Graph (adjacency list) space O(V+E)     add place O(1)    add path O(1)
 BFS O(V+E)      DFS O(V+E)
 Hash table      average O(1), worst O(n)
 Linear search   O(n)     Binary search O(log n)
 Insertion sort  best O(n), worst O(n^2)
 Stack / queue   push, pop, enqueue, dequeue O(1)
 Delete a place  O(sum of the sizes of its neighbours' lists)

5. THINGS TO KNOW BEFORE YOU WRITE THE REPORT
---------------------------------------------
 * BFS finds the fewest HOPS, not always the shortest distance. Two places can also be joined by
   two paths (for example Gate 1 and CBM). The route total uses the shorter one.
 * The GUI map is a rough sketch (x,y in the data file), not a to-scale map.
 * Distances are the longer of the map and walked values (group rule). The report must say so.
 * Only claim what you tested: run each menu option, and write the result in your test table.
 * Names cannot contain a comma. Names are not case sensitive.
 * Speed-test numbers depend on YOUR computer. Report what you measure.

6. DATA FILE FORMAT
-------------------
 L,name,x,y            a place
 P,from,to,distance    a two-way path, in metres
 Lines starting with # are comments. Bad lines are skipped and listed when the file loads.
