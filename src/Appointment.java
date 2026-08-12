import java.util.*;

public class Appointment implements Comparable<Appointment>
{
    int    appointmentId;
    int    patientId;
    int    doctorId;
    String date;
    String time;
    String status;
    int    severity;   // 1 = Critical, 2 = Serious, 3 = Normal (used by triage queue)

    public Appointment() {}

    public Appointment(int appointmentId, int patientId, int doctorId,
                       String date, String time, String status)
    {
        this.appointmentId = appointmentId;
        this.patientId     = patientId;
        this.doctorId      = doctorId;
        this.date          = date;
        this.time          = time;
        this.status        = status;
    }

    public void read()
    {
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter Patient ID : ");
        patientId = Integer.parseInt(sc.nextLine());
        System.out.print("Enter Doctor ID  : ");
        doctorId  = Integer.parseInt(sc.nextLine());
        System.out.print("Enter Date (yyyy-mm-dd) : ");
        date  = sc.nextLine();
        System.out.print("Enter Time (hh:mm)      : ");
        time  = sc.nextLine();
        status = "Booked";
    }

    public void display()
    {
        System.out.printf("%-6d %-12d %-12d %-14s %-10s %-12s%n",
                appointmentId, patientId, doctorId, date, time, status);
    }

    // Lower severity value => higher priority in the triage queue
    @Override
    public int compareTo(Appointment other)
    {
        return Integer.compare(this.severity, other.severity);
    }
}

