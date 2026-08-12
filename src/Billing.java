import java.sql.*;
import java.util.*;

public class Billing
{
    int    billId;
    int    patientId;
    int    doctorId;
    double consultation;
    double medicine;
    double test;
    double total;
    String date;

    public Billing() {}

    // =============================================================
    //  GENERATE BILL  (ADMIN)  - uses PROCEDURE + TRIGGER (DBMS)
    // =============================================================
    public static void generateBill()
    {
        Scanner sc = HealthCareManagement.sc;

        System.out.print("Enter Patient Name : ");
        String name = sc.nextLine();

        // find patient by name
        Patient p = HealthCareManagement.getPatientByName(name);
        if (p == null)
        {
            System.out.println(">> Patient '" + name + "' not found!");
            return;
        }

        // use the doctor already assigned to this patient (from appointment)
        Doctor d = HealthCareManagement.getAssignedDoctor(p.patientId);
        if (d == null)
        {
            // no appointment yet -> assign an available doctor by disease
            String spec = HealthCareManagement.specializationForDisease(p.disease);
            d = HealthCareManagement.findAvailableDoctorBySpecialization(spec);
        }
        if (d == null)
        {
            System.out.println(">> No doctor assigned/available for this patient.");
            return;
        }

        // read charges + date safely
        double cons = 0, med = 0, test = 0;
        try
        {
            System.out.print("Consultation Fee : ");
            cons = Double.parseDouble(sc.nextLine());
            System.out.print("Medicine Charges : ");
            med  = Double.parseDouble(sc.nextLine());
            System.out.print("Lab Test Charges : ");
            test = Double.parseDouble(sc.nextLine());
        }
        catch (Exception e)
        {
            System.out.println(">> Invalid input! Enter numbers only. Billing cancelled.");
            return;
        }

        // payment method (Cash / Card)
        String payMethod = "";
        while (true)
        {
            System.out.print("Payment Method (Cash/Card): ");
            payMethod = sc.nextLine();
            if (payMethod.equalsIgnoreCase("Cash") || payMethod.equalsIgnoreCase("Card"))
            {
                payMethod = payMethod.substring(0, 1).toUpperCase()
                        + payMethod.substring(1).toLowerCase();
                break;
            }
            else
                System.out.println(">> Enter Cash or Card only!");
        }

        // current date and time (strict java-2)
        java.util.Date now = new java.util.Date();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String currentDT = sdf.format(now);

        // call the stored PROCEDURE (trigger auto-fills total)
        try
        {
            CallableStatement cs = DBConnection.con.prepareCall("{call sp_generate_bill(?,?,?,?,?,?)}");
            cs.setInt(1, p.patientId);
            cs.setInt(2, d.doctorId);
            cs.setDouble(3, cons);
            cs.setDouble(4, med);
            cs.setDouble(5, test);
            cs.setTimestamp(6, new java.sql.Timestamp(now.getTime()));
            cs.execute();

            double total = cons + med + test;   // matches trigger result

            // receipt prints: name, disease, gender, blood group + charges + total
            System.out.println("\n=================== BILL RECEIPT ===================");
            System.out.println(" Patient Name   : " + p.name);
            System.out.println(" Disease        : " + p.disease);
            System.out.println(" Gender         : " + (p.gender != null ? p.gender : "N/A"));
            System.out.println(" Blood Group    : " + (p.bloodGroup != null ? p.bloodGroup : "N/A"));
            System.out.println(" Assigned Doctor: " + d.name + " (" + d.specialization + ")");
            System.out.println(" Date & Time    : " + currentDT);
            System.out.println(" Payment Method : " + payMethod);
            System.out.println("----------------------------------------------------");
            System.out.println(" Consultation   : Rs. " + cons);
            System.out.println(" Medicine       : Rs. " + med);
            System.out.println(" Lab Test       : Rs. " + test);
            System.out.println("----------------------------------------------------");
            System.out.println(" TOTAL          : Rs. " + total + "   (auto by TRIGGER)");
            System.out.println("====================================================");
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    // =============================================================
    //  VIEW MY BILL BY NAME  (PATIENT)
    // =============================================================
    public static void viewBillByName(String name)
    {
        System.out.println("\n----- BILLS FOR PATIENT: " + name + " -----");
        System.out.printf("%-7s %-12s %-12s %-10s %-10s %-10s %-10s%n",
                "BillID", "PatientID", "DoctorID", "Consult", "Medicine", "Test", "Total");
        try
        {
            String sql = "SELECT b.* FROM billing b JOIN patient p ON b.patient_id = p.patient_id "
                    + "WHERE p.name = ?";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql);
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            boolean found = false;
            while (rs.next())
            {
                found = true;
                System.out.printf("%-7d %-12d %-12d %-10.2f %-10.2f %-10.2f %-10.2f%n",
                        rs.getInt("bill_id"), rs.getInt("patient_id"), rs.getInt("doctor_id"),
                        rs.getDouble("consultation"), rs.getDouble("medicine"),
                        rs.getDouble("test"), rs.getDouble("total"));
            }
            if (!found)
                System.out.println(">> No bills found for patient '" + name + "'.");
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    // =============================================================
    //  UPDATE MY BILL BY NAME  (PATIENT)
    // =============================================================
    public static void updateBillByName(String name)
    {
        Scanner sc = HealthCareManagement.sc;
        Patient p = HealthCareManagement.getPatientByName(name);
        if (p == null)
        {
            System.out.println(">> Patient '" + name + "' not found!");
            return;
        }
        // show current bills
        viewBillByName(name);

        System.out.print("\nEnter Bill ID to update : ");
        int billId;
        try { billId = Integer.parseInt(sc.nextLine()); }
        catch (Exception e) { System.out.println(">> Invalid Bill ID."); return; }

        double cons = 0, med = 0, test = 0;
        try
        {
            System.out.print("New Consultation Fee : ");
            cons = Double.parseDouble(sc.nextLine());
            System.out.print("New Medicine Charges : ");
            med  = Double.parseDouble(sc.nextLine());
            System.out.print("New Lab Test Charges : ");
            test = Double.parseDouble(sc.nextLine());
        }
        catch (Exception e)
        {
            System.out.println(">> Invalid input! Enter numbers only.");
            return;
        }
        double total = cons + med + test;

        try
        {
            String sql = "UPDATE billing SET consultation=?, medicine=?, test=?, total=? WHERE bill_id=?";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql);
            ps.setDouble(1, cons);
            ps.setDouble(2, med);
            ps.setDouble(3, test);
            ps.setDouble(4, total);
            ps.setInt(5, billId);
            int rows = ps.executeUpdate();
            if (rows > 0) System.out.println(">> Bill updated successfully!");
            else          System.out.println(">> Bill ID not found.");
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
