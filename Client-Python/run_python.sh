# To run the program with the default arguments, simply execute:
# ./run_python.sh
# This will run the script with the default values:
# - host_port = localhost:2001
# - client_id = 1

# If you want to use different arguments, you can specify them like this:
# ./run_python.sh <host_port> <client_id>
# For example:
# ./run_python.sh localhost:5000 42
# This will run the script with the values:
# - host_port = localhost:5000
# - client_id = 42


#!/bin/bash

# Set the environment variable to prevent the creation of .pyc files
export PYTHONDONTWRITEBYTECODE=1

# Define the Python script to be executed
SCRIPT="client_main.py"

# Check if arguments are provided, if so, use the provided arguments
if [ $# -eq 2 ]; then
    ARG1=$1
    ARG2=$2
    ARG3=""
elif [ $# -eq 3 ]; then
    ARG1=$1
    ARG2=$2
    ARG3=$3
else
    # If no arguments are passed, use default values
    ARG1="localhost:2001"
    ARG2="10"
    ARG3="" #"-debug"
fi

# Execute the Python script with the defined arguments
python3 $SCRIPT $ARG1 $ARG2 $ARG3

