import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;


public class Client {
	DatagramSocket socket;
	static final int RETRY_LIMIT = 4;	/* 
	 * UTILITY METHODS PROVIDED FOR YOU 
	 * Do NOT edit the following functions:
	 *      exitErr
	 *      checksum
	 *      checkFile
	 *      isCorrupted  
	 *      
	 */

	/* exit unimplemented method */
	public void exitErr(String msg) {
		System.out.println("Error: " + msg);
		System.exit(0);
	}	

	/* calculate the segment checksum by adding the payload */
	public int checksum(String content, Boolean corrupted)
	{
		if (!corrupted)  
		{
			int i; 
			int sum = 0;
			for (i = 0; i < content.length(); i++)
				sum += (int)content.charAt(i);
			return sum;
		}
		return 0;
	}


	/* check if the input file does exist */
	File checkFile(String fileName)
	{
		File file = new File(fileName);
		if(!file.exists()) {
			System.out.println("SENDER: File does not exists"); 
			System.out.println("SENDER: Exit .."); 
			System.exit(0);
		}
		return file;
	}


	/* 
	 * returns true with the given probability 
	 * 
	 * The result can be passed to the checksum function to "corrupt" a 
	 * checksum with the given probability to simulate network errors in 
	 * file transfer 
	 */
	public boolean isCorrupted(float prob)
	{ 
		double randomValue = Math.random();   
		return randomValue <= prob; 
	}



	/*
	 * The main method for the client.
	 * Do NOT change anything in this method.
	 *
	 * Only specify one transfer mode. That is, either nm or wt
	 */

	public static void main(String[] args) throws IOException, InterruptedException {
		if (args.length < 5) {  //If the number of arguments is less than 5, prompt user then exit
			System.err.println("Usage: java Client <host name> <port number> <input file name> <output file name> <nm|wt>");
			System.err.println("host name: is server IP address (e.g. 127.0.0.1) ");
			System.err.println("port number: is a positive number in the range 1025 to 65535");
			System.err.println("input file name: is the file to send");
			System.err.println("output file name: is the name of the output file");
			System.err.println("nm selects normal transfer|wt selects transfer with time out");
			System.exit(1);
		}

		Client client = new Client();  // Create an instance of Client
		String hostName = args[0];
		int portNumber = Integer.parseInt(args[1]);
		InetAddress ip = InetAddress.getByName(hostName);
		File file = client.checkFile(args[2]);
		String outputFile =  args[3];
		System.out.println ("----------------------------------------------------");
		System.out.println ("SENDER: File "+ args[2] +" exists  " );
		System.out.println ("----------------------------------------------------");
		System.out.println ("----------------------------------------------------");
		String choice=args[4];
		float loss = 0;
		Scanner sc=new Scanner(System.in);  


		System.out.println ("SENDER: Sending meta data");
		client.sendMetaData(portNumber, ip, file, outputFile);  // Send metadata

		if (choice.equalsIgnoreCase("wt")) {  // If wt, ask user for probability of loss
			System.out.println("Enter the probability of a corrupted checksum (between 0 and 1): ");
			loss = sc.nextFloat();
		} 

		System.out.println("------------------------------------------------------------------");
		System.out.println("------------------------------------------------------------------");
		switch(choice)
		{
		case "nm":
			client.sendFileNormal (portNumber, ip, file);
			break;

		case "wt": 
			client.sendFileWithTimeOut(portNumber, ip, file, loss);
			break; 
		default:  // If not nm or wt entered, output error
			System.out.println("Error! mode is not recognised");
		} 


		System.out.println("SENDER: File is sent\n");
		sc.close(); 
	}


	/*
	 * THE THREE METHODS THAT YOU HAVE TO IMPLEMENT FOR PART 1 and PART 2
	 * 
	 * Do not change any method signatures 
	 */

	/* TODO: send metadata (file size and file name to create) to the server 
	 * outputFile: is the name of the file that the server will create
	*/
	public void sendMetaData(int portNumber, InetAddress IPAddress, File file, String outputFile) {
		long filelength = file.length();  // Gets size of the file
		int filesize = (int)filelength;  // Cast size of the file to int
		MetaData metaData = new MetaData();  // Creates instance of metadata
		metaData.setName(outputFile);  // Sets name of output file
		metaData.setSize(filesize);  // Sets size of output file
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		try{
			ObjectOutputStream objectStream = new ObjectOutputStream(outputStream);
			objectStream.writeObject(metaData);
			byte[] data = outputStream.toByteArray();  // Turn metadata object into bytes
			DatagramPacket sendPacket = new DatagramPacket(data, data.length, IPAddress, portNumber);  // Turn into packet
			socket = new DatagramSocket();
			socket.send(sendPacket);  // Send to server
		}
		catch (IOException e ){
			System.out.println("Error occurred");
		}
	}

	public void receiveAck(Segment segment) throws IOException {  //Throws an IO exception to the method above
		System.out.println("Waiting for Acknowledgement");
		try {
			byte[] incoming = new byte[1024];  //Create buffer for new byte
			DatagramPacket acknowledge = new DatagramPacket(incoming, incoming.length);  //Create new packet
			socket.receive(acknowledge);  //Receive data for the packet
			byte[] data = acknowledge.getData();  // Get data from the packet
			ByteArrayInputStream in = new ByteArrayInputStream(data);
			ObjectInputStream is = new ObjectInputStream(in);
			Segment ack = (Segment) is.readObject();  // get the segment out of the packet
			if ((ack.getSq() == segment.getSq()) && (ack.getType() == SegmentType.Ack)){  //If all is good, Ack got
				System.out.println("Acknowledgement got");
			}}
		catch (ClassNotFoundException e){
			System.out.println("Class not found exception occurred");
		}
	}

	public int sqSwitch(int sq){  // Switches the value of sq. Reduces code duplication
		if (sq ==0){
			sq =1;
		}
		else{
			sq = 0;
		}
		return sq;
	}

	public ArrayList<char[]> fileReadIn(File file) {  //Method to read contents of a file then return it
		char[] full = new char[((int) file.length())];  // Create an array of characters
		try {
			FileInputStream fi = new FileInputStream(file);  //Open file in the file output stream
			byte[] bytes = new byte[(int) file.length()];
			fi.read(bytes);  // Read in file in bytes
			for (int i = 0; i < bytes.length; i++) full[i] = (char) bytes[i];  // Turn bytes into characters
		} catch (FileNotFoundException ex) {
			System.out.println("Sender: File specified not found");
			throw new RuntimeException(ex);
		} catch (IOException ex) {
			System.out.println("Sender: IO Exception occured");
		}
		long filesize = file.length();  //Get length of the file
		int remaining = (int) filesize;  //Cast to int
		System.out.println(Arrays.toString(full));  // Print to console to ensure the file is read in correctly
		//Goal, read in 4 bytes in a row, then break new buffer and go again
		int count = 0;
		int sq = 0;
		ArrayList<char[]> payloads = new ArrayList<>();  // Arraylist of char arrays
		while (remaining > 0) {
			//idea: take away each time from remaining
			if (remaining >= 4) {  //If remaining>4 , then use for loop to input into buffer
				char[] buffer = new char[4];
				for (int j = 0; j < 4; j++) {
					buffer[j] = full[count];
					//System.out.println("buffer is: "+ Arrays.toString(buffer));
					count += 1;
					//System.out.println("Payload array is: "+ payloads.toString());
				}
				payloads.add(buffer);  // add buffer to payloads
				System.out.println(buffer);
				remaining -= 4;
			}
			if ((remaining < 4) && (remaining>0)) {  // If 0<remaining<4 then put remaining elements in buffer
				char[] buffer = new char[remaining];
				for (int k = 0; k < remaining; k++) {
					buffer[k] = full[count];
					count += 1;
					System.out.println("Buffer is :"+ Arrays.toString(buffer));
				}
				payloads.add(buffer);  // add buffer to payloads
				System.out.println("Buffer is ending :"+ Arrays.toString(buffer));
				System.out.println("------------------------------------------------");
				remaining = 0;


			}
		}
		return payloads;  // Returns arraylist of char arrays
	}
		/* TODO: Send the file to the server without corruption*/
	public void sendFileNormal(int portNumber, InetAddress IPAddress, File file) {
		//each segment has a payload of up to 4 bytes
		//for each received segment, the server validates the checksum and sends an ACK

		ArrayList<char[]> payloads = fileReadIn(file);  // Gets payloads from file
		int sq = 0;  // Set sq
		for (int i = 0; i < payloads.size(); i++) {
			char[] buffer = payloads.get(i);
			String payload = "";
			for (int j = 0; j < buffer.length; j++) payload += buffer[j];  // Read in payload from buffer
			System.out.println("Payload is " + payload);
			Segment segment = new Segment();  // Create a new segment
			segment.setPayLoad(payload);
			segment.setType(SegmentType.Data);
			segment.setChecksum(checksum(payload, false));
			segment.setSq(sq);
			segment.setSize(payload.length());
			ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
			try {
				ObjectOutputStream objectOutputStream = new ObjectOutputStream(outputStream);
				objectOutputStream.writeObject(segment);
				byte[] data = outputStream.toByteArray();
				DatagramPacket sentPacket = new DatagramPacket(data, data.length, IPAddress, portNumber);
				// Create packet to send
				socket = new DatagramSocket(); // Initialise socket
				socket.send(sentPacket);  // Send segment to server
				System.out.println("Sent segment to server");
				receiveAck(segment);  // Wait for acknowledgement
				System.out.println("------------------------------------------------");

			} catch (IOException e) {
				System.out.println("An error occurred sending the segment");
			}
			sq = sqSwitch(sq);
		}
	}


	public void sendSegmentTimeout(int portNumber, InetAddress IPAddress, String payload, int sq , float loss, int trys) {
		if (trys<=0){  //If the amount of tries is up, kill the program
			exitErr("Too many retries on packet");
		}
		Segment segment = new Segment();  // Create segment
		segment.setPayLoad(payload);
		segment.setType(SegmentType.Data);
		segment.setChecksum(checksum(payload, isCorrupted(loss)));  // check to see if checksum simulates corruption
		segment.setSq(sq);
		segment.setSize(payload.length());
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		try {
			ObjectOutputStream objectOutputStream = new ObjectOutputStream(outputStream);
			objectOutputStream.writeObject(segment);
			byte[] data = outputStream.toByteArray();
			DatagramPacket sentPacket = new DatagramPacket(data, data.length, IPAddress, portNumber);  // Create packet
			socket.send(sentPacket);  // Send packet
			System.out.println("Sent segment to server");
			receiveAck(segment);  // Wait for acknowledgement
			System.out.println("------------------------------------------------");


		} catch (IOException e) {  //If an error occurs (Like a timeout) try again
			System.out.println("An error occurred sending the segment or no acknowledgement arrived.");
			System.out.println("\t\t>>>>>>> Client: Resending ACK <<<<<<<<<");
			sendSegmentTimeout(portNumber, IPAddress, payload, sq, loss, trys-1);  //Recursive call to the function
		}
	}


		/* TODO: This function is essentially the same as the sendFileNormal function
	 *      except that it resends data segments if no ACK for a segment is 
	 *      received from the server.*/
	public void sendFileWithTimeOut(int portNumber, InetAddress IPAddress, File file, float loss) {
		ArrayList<char[]> payloads = fileReadIn(file);  // Read in array of payloads from file
		try {
			socket = new DatagramSocket();  //Create socket
			socket.setSoTimeout(50);  //Set socket timeout
			int sq = 0;
			System.out.println("payload array is: "+payloads.toString());
			for (int i = 0; i < payloads.size(); i++) {  // Gets the payload from the arraylist
				char[] buffer = payloads.get(i);
				String payload = "";
				for (int j = 0; j < buffer.length; j++) payload += buffer[j];  // Put payload into string
				System.out.println("Payload is " + payload);
				sendSegmentTimeout(portNumber, IPAddress, payload, sq, loss, RETRY_LIMIT);  //Pass to send segment function
				sq = sqSwitch(sq); //Switch sq
			}}
		catch (SocketException e){
			System.out.println("Socket exception occurred");
		}}

}