# TupleSpaces

Distributed Systems Project 2025

*(fill the line below with the group identifier, for example A25 or T25, and then delete this line)*  
**Group A52**

*(choose one of the following levels and erase the other one)*  
**Difficulty level: I am Death incarnate!**


### Code Identification

In all source files (namely in the *groupId*s of the POMs), replace __GXX__ with your group identifier. The group
identifier consists of either A or T followed by the group number - always two digits. This change is important for 
code dependency management, to ensure your code runs using the correct components and not someone else's.

### Team Members

*(fill the table below with the team members, and then delete this line)*

| Number | Name              | User                             | Email                               |
|--------|-------------------|----------------------------------|-------------------------------------|
| 106468  | Martim Aires de Sousa | <https://github.com/martimasousa>   | <mailto:martim.aires.de.sousa@tecnico.ulisboa.pt>   |
| 106324  | Cristiano Pantea      | <https://github.com/crispantea>     | <mailto:cristianopantea@tecnico.ulisboa.pt>         |
| 106064  | Miguel Casimiro Barbosa     | <https://github.com/MiguelCBarbosa> | <mailto:miguel.c.barbosa@tecnico.ulisboa.pt> |

## Getting Started

The overall system is made up of several modules.
The definition of messages and services is in _Contract_.

See the [Project Statement](https://github.com/tecnico-distsys/Tuplespaces-2025) for a complete domain and system description.

### Prerequisites

The Project is configured with Java 17 (which is only compatible with Maven >= 3.8), but if you want to use Java 11 you
can too -- just downgrade the version in the POMs.

To confirm that you have them installed and which versions they are, run in the terminal:

```s
javac -version
mvn -version
```

### Installation

1. We recommend using a virtual environment to install the Python dependencies and run the Python client:
   1. Create a virtual environment:
       ```
       python3 -m venv .venv
       ```
   2. Activate the virtual environment:
       ```
       source .venv/bin/activate
       ```
   3. Install the necessary packages:
       ```
       python3 -m pip install grpcio grpcio-tools
       ```
   **Note:** If you want to deactivate the virtual environment:
    ```
    deactivate
    ```

2. To compile and install all modules:
    ```s
    mvn clean install
    ```

3. To generate the `Contract` objects for Python:
    ```
    cd Contract && mvn exec:exec && cd ..
    ```



## Built With

* [Maven](https://maven.apache.org/) - Build and dependency management tool;
* [gRPC](https://grpc.io/) - RPC framework.
