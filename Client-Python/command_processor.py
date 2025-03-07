from typing import List

import sys
import grpc
import TupleSpaces_pb2_grpc, TupleSpaces_pb2

class CommandProcessor:
    SPACE = " "
    BGN_TUPLE = "<"
    END_TUPLE = ">"
    PUT = "put"
    READ = "read"
    TAKE = "take"
    EXIT = "exit"
    GET_TUPLE_SPACES_STATE = "getTupleSpacesState"

    def __init__(self, client_service, debug_mode):
        self.client_service = client_service
        self.debug_mode = debug_mode

    def debug(self, message):
        if self.debug_mode:
            print("[DEBUG] " + message, file=sys.stderr)

    def parse_input(self):
        exit_flag = False
        while not exit_flag:
            try:
                line = input("> ").strip()
                split = line.split(self.SPACE)
                command = split[0]

                if command == self.PUT:
                    self.put(split)
                elif command == self.READ:
                    self.read(split)
                elif command == self.TAKE:
                    self.take(split)
                elif command == self.GET_TUPLE_SPACES_STATE:
                    self.get_tuple_spaces_state()
                elif command == self.EXIT:
                    exit_flag = True
                    self.client_service.shutdown()
                else:
                    self.print_usage()
            except EOFError:
                break

    def put(self, split: List[str]):
        # check if the input is valid
        if not self.input_is_valid(split):
            self.print_usage()
            return

        # get the tuple
        tuple_data = split[1]
        try:
            self.client_service.get_stub().put(TupleSpaces_pb2.PutRequest(newTuple=tuple_data))
            
            # messages
            self.debug("PUT command sent.")
            print("OK")
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")

            
            

        print()

    def read(self, split: List[str]):
        # check if the input is valid
        if not self.input_is_valid(split):
            self.print_usage()
            return

        # get the tuple
        tuple_data = split[1]
        try:
            response = self.client_service.get_stub().read(TupleSpaces_pb2.ReadRequest(searchPattern=tuple_data)).result

            # messages
            self.debug("READ command sent.")
            self.debug("(READ RESPONSE) Received: " + str(response))
            print("OK")
            print(response)
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")

        print()

    def take(self, split: List[str]):
        # check if the input is valid
        if not self.input_is_valid(split):
            self.print_usage()
            return

        # get the tuple
        tuple_data = split[1]
        try:
            response = self.client_service.get_stub().take(TupleSpaces_pb2.TakeRequest(searchPattern=tuple_data)).result

            # messages
            self.debug("TAKE command sent.")
            self.debug("(TAKE RESPONSE) Received: " + str(response))
            print("OK")
            print(response)
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")

        print()

    def get_tuple_spaces_state(self):

        try:
            response = self.client_service.get_stub().getTupleSpacesState(TupleSpaces_pb2.getTupleSpacesStateRequest()).tuple
            
            # messages
            self.debug("getTupleSpacesState command sent.")
            self.debug("(getTupleSpacesState RESPONSE) Received: " + str(response))
            print("OK")
            print(response)
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")

        print()


    def print_usage(self):
        print("Usage:\n"
              "- put <element[,more_elements]>\n"
              "- read <element[,more_elements]>\n"
              "- take <element[,more_elements]>\n"
              "- getTupleSpacesState\n"
              "- sleep <integer>\n"
              "- exit\n")

    def input_is_valid(self, input_data: List[str]) -> bool:
        if (len(input_data) < 2
                or not input_data[1].startswith(self.BGN_TUPLE)
                or not input_data[1].endswith(self.END_TUPLE)
                or len(input_data) > 2):
            return False
        return True