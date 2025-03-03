import sys
from typing import List
from client_service import ClientService
from command_processor import CommandProcessor

class ClientMain:
    @staticmethod
    def main(args: List[str]):
        print("Python Client")

        # receive and print arguments
        # print(f"Received {len(args)} arguments")
        # for i, arg in enumerate(args):
        #     print(f"arg[{i}] = {arg}")

        # check arguments
        if len(args) != 2 and len(args) != 3:
            print("Argument(s) missing!", file=sys.stderr)
            print("Usage: python3 client_main.py <host:port> <client_id> [-debug]", file=sys.stderr)
            return

        # Get the host and port of the server or front-end
        host_port = args[0]
        client_id = args[1]

        debug_mode = False
        if (len(args) == 3):
            if (args[2] == "-debug"):
                debug_mode = True
                print("Running in debug mode...")
            else:
                print("Wrong argument(s)!")
                print("Usage: python3 client_main.py <host:port> <client_id> [-debug]")
                return

        parser = CommandProcessor(ClientService(host_port, client_id), debug_mode)
        parser.parse_input()


if __name__ == "__main__":
    ClientMain.main(sys.argv[1:])