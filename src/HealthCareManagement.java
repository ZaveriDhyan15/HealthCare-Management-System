/*
 * ============================================================================
 *   HEALTH CARE MANAGEMENT SYSTEM (HCMS) - VERSION 3
 *   Pure Console | Java + JDBC + MySQL (XAMPP) + Data Structures + DBMS
 *
 *   ROLES
 *     ADMIN   : Generate Bill (procedure+trigger), View Doctors
 *     PATIENT : Normal Checkup (register / book / update bill / update data)
 *               Emergency (name + disease -> doctor auto assigned)
 *
 *   DOCTOR ASSIGNMENT : by DISEASE (not by ID) using a HashMap map.
 *   BILLING           : uses STORED PROCEDURE + TRIGGER (DBMS).
 *
 *   DATA STRUCTURES
 *     ArrayList -> patient / doctor / appointment lists
 *     HashMap   -> patient & doctor by ID + disease->specialization map
 *     Comparator-> sort doctors by experience
 * ============================================================================
 */
import java.sql.*;
import java.util.*;

public class HealthCareManagement
{
    // ---------- data structures ----------------------------------------
    static ArrayList<Patient> patientList = new ArrayList<Patient>();
    static ArrayList<Doctor> doctorList = new ArrayList<Doctor>();
    static ArrayList<Appointment> appointmentList = new ArrayList<Appointment>();
    static HashMap<Integer, Patient> patientMap = new HashMap<Integer, Patient>();
    static HashMap<Integer, Doctor> doctorMap = new HashMap<Integer, Doctor>();
    static HashMap<String, String> diseaseMap = new HashMap<String, String>(); // disease->specialization

    // Numbered disease menus (Array is a Data Structure).
    // Option 7 is always "Other" and routes to a General Physician.
    static String[] normalDiseases = {"Diabetes", "Fever", "Fracture", "Asthma", "Arthritis", "Allergy"};
    static String[] emergencyDiseases = {"Fracture", "Asthma", "Hypertension", "Cancer", "Dengue", "Pneumonia"};

    static Scanner sc = new Scanner(System.in);

    // ====================================================================
    //                              MAIN
    // ====================================================================
    public static void main(String[] args)
    {
        if (DBConnection.con == null)
        {
            System.out.println("Cannot start without database. Exiting.");
            return;
        }

        // disease -> specialization map (HashMap, a Data Structure).
        // Lower-case keys make assignment case-insensitive.
        diseaseMap.put("fracture", "Orthopedic");
        diseaseMap.put("arthritis", "Orthopedic");
        diseaseMap.put("allergy", "Dermatologist");
        diseaseMap.put("migraine", "Neurologist");
        diseaseMap.put("headache", "Neurologist");
        diseaseMap.put("hypertension", "Cardiologist");
        // All unmapped diseases and every disease entered through Other
        // are assigned to a General Physician.

        loadPatients();
        loadDoctors();
        loadAppointments();

        int choice;
        do
        {
            System.out.println("\n================= HCMS LOGIN =================");
            System.out.println(" 1. Admin");
            System.out.println(" 2. Patient");
            System.out.println(" 0. Exit");
            System.out.println("==============================================");
            choice = readMenuChoice("Enter choice : ", 0, 2);

            if (choice == 1) { if (adminLogin()) adminMenu(); }
            else if (choice == 2) { patientMenu(); }
            else if (choice == 0) { System.out.println("Thank you for using HCMS. Stay healthy!"); }
            else { System.out.println("Invalid choice!"); }
        } while (choice != 0);
    }

    // ====================================================================
    //   ADMIN LOGIN (if/else against the admin table)
    // ====================================================================
    static boolean adminLogin()
    {
        String username;
        while (true)
        {
            System.out.print("Enter Admin Username : ");
            username = sc.nextLine().trim();
            if (username.length() == 0)
                System.out.println(">> Username cannot be empty!");
            else if (username.length() > 50)
                System.out.println(">> Username too long! Max 50 characters.");
            else
                break;
        }

        String password;
        while (true)
        {
            System.out.print("Enter Admin Password : ");
            password = sc.nextLine();
            if (password.length() == 0)
                System.out.println(">> Password cannot be empty!");
            else if (password.length() > 50)
                System.out.println(">> Password too long! Max 50 characters.");
            else
                break;
        }
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "SELECT * FROM admin WHERE username=? AND password=?");
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) { System.out.println(">> Login successful! Welcome " + username); return true; }
            else           { System.out.println(">> Invalid username or password! Access denied."); return false; }
        }
        catch (Exception e) { System.out.println(">> Login error."); e.printStackTrace(); return false; }
    }

    // ====================================================================
    //   ADMIN MENU
    // ====================================================================
    static void adminMenu()
    {
        int choice;
        do
        {
            System.out.println("\n--------------- ADMIN PANEL ---------------");
            System.out.println(" 1. Generate Bill");
            System.out.println(" 2. Add Doctor");
            System.out.println(" 3. Update Bill");
            System.out.println(" 4. View All Doctors");
            System.out.println(" 5. Complete Appointment");
            System.out.println(" 6. Emergency Logs");
            System.out.println(" 7. Revenue Report");
            System.out.println(" 0. Logout");
            System.out.println("------------------------------------------");
            choice = readMenuChoice("Enter choice : ", 0, 7);

            switch (choice)
            {
                case 1:  Billing.generateBill(); break;
                case 2:  addDoctor();            break;
                case 3:  updateBillAdmin();      break;
                case 4:  viewDoctors();          break;
                case 5:  completeAppointment();  break;
                case 6:  viewEmergencyCases();   break;
                case 7:  revenueReport();        break;
                case 0:  System.out.println(">> Logged out from Admin."); break;
                default: System.out.println("Invalid choice!");
            }
        } while (choice != 0);
    }

    // ====================================================================
    //   ADMIN: ADD DOCTOR + UPDATE BILL (by patient name)
    // ====================================================================
    static void addDoctor()
    {
        Doctor d = new Doctor();
        d.read(); // full validation carried over
        try
        {
            String sql = "INSERT INTO doctor(name,specialization,phone,email,experience) VALUES(?,?,?,?,?)";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, d.name);
            ps.setString(2, d.specialization);
            ps.setString(3, d.phone);
            ps.setString(4, d.email);
            ps.setInt(5, d.experience);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) d.doctorId = rs.getInt(1);
            doctorList.add(d);
            doctorMap.put(d.doctorId, d);
            System.out.println(">> Doctor added successfully! ID = " + d.doctorId);
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    static void updateBillAdmin()
    {
        String name = readName("Enter Patient Name: ");
        Billing.updateBillByName(name);
    }

    // ====================================================================
    //   PATIENT MENU (Normal Checkup / Emergency / Logout)
    // ====================================================================
    static void patientMenu()
    {
        int choice;
        do
        {
            System.out.println("\n--------------- PATIENT PANEL ---------------");
            System.out.println(" 1. Normal Checkup");
            System.out.println(" 2. Emergency");
            System.out.println(" 0. Logout");
            System.out.println("--------------------------------------------");
            choice = readMenuChoice("Enter choice : ", 0, 2);

            if (choice == 1) normalCheckupMenu();
            else if (choice == 2) emergency();
            else if (choice == 0) System.out.println(">> Logged out from Patient.");
            else System.out.println("Invalid choice!");
        } while (choice != 0);
    }

    // ====================================================================
    //   NORMAL CHECKUP SUB-MENU
    // ====================================================================
    static void normalCheckupMenu()
    {
        int choice;
        do
        {
            System.out.println("\n-------------- NORMAL CHECKUP --------------");
            System.out.println(" 1. Register as Patient");
            System.out.println(" 2. Book Appointment");
            System.out.println(" 3. Update My Data");
            System.out.println(" 4. Cancel My Appointment");
            System.out.println(" 5. Reschedule My Appointment");
            System.out.println(" 6. Download Treatment Summary");
            System.out.println(" 0. Back");
            System.out.println("-------------------------------------------");
            choice = readMenuChoice("Enter choice : ", 0, 6);

            switch (choice)
            {
                case 1:  registerPatient();          break;
                case 2:  bookAppointment();          break;
                case 3:  updateMyData();             break;
                case 4:  cancelMyAppointment();      break;
                case 5:  rescheduleMyAppointment();  break;
                case 6:  downloadTreatmentSummary(); break;
                case 0:  System.out.println(">> Back to Patient Panel."); break;
                default: System.out.println("Invalid choice!");
            }
        } while (choice != 0);
    }

    // ====================================================================
    //   DISEASE -> DOCTOR ASSIGNMENT HELPERS
    // ====================================================================
    static String specializationForDisease(String disease)
    {
        if (disease == null)
            return "General Physician";
        else
        {
            String spec = diseaseMap.get(disease.toLowerCase());
            if (spec == null)
                return "General Physician";
            else
                return spec;
        }
    }

    // find a doctor of the specialization who is NOT already assigned to a patient
    static Doctor findAvailableDoctorBySpecialization(String spec)
    {
        for (Doctor d : doctorList)
            if (d.specialization.equalsIgnoreCase(spec) && !isDoctorAssigned(d.doctorId))
                return d;
        return null;
    }

    // a doctor is "assigned" if they have an ACTIVE appointment
    // (Cancelled / Done appointments do NOT count -> doctor becomes free)
    static boolean isDoctorAssigned(int doctorId)
    {
        for (Appointment a : appointmentList)
            if (a.doctorId == doctorId
                    && !a.status.equalsIgnoreCase("Cancelled")
                    && !a.status.equalsIgnoreCase("Done")
                    && !a.status.equalsIgnoreCase("Completed"))
                return true;
        return false;
    }

    // get the doctor already assigned to a patient (from their appointment)
    static Doctor getAssignedDoctor(int patientId)
    {
        Doctor assigned = null;
        for (Appointment a : appointmentList)
        {
            if (a.patientId == patientId && a.status != null
                    && !a.status.equalsIgnoreCase("Cancelled"))
                assigned = doctorMap.get(a.doctorId);
        }
        return assigned;
    }

    static Patient getPatientByName(String name)
    {
        if (name == null || name.trim().length() == 0)
            return null;
        else
        {
            String wanted = name.trim();
            for (Patient p : patientList)
            {
                if (p.name != null && p.name.equalsIgnoreCase(wanted))
                    return p;
            }
            return null;
        }
    }

    // ====================================================================
    //   VALIDATION HELPERS (basic Java, if/else, loops; no regex)
    // ====================================================================
    static int readMenuChoice(String prompt, int minimum, int maximum)
    {
        while (true)
        {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!isAllDigits(input))
                System.out.println(">> Choice must contain digits only!");
            else if (input.length() != 1)
                System.out.println(">> Enter one menu number only!");
            else
            {
                int choice = Integer.parseInt(input);
                if (choice < minimum || choice > maximum)
                    System.out.println(">> Invalid choice! Enter between " + minimum + " and " + maximum + ".");
                else
                    return choice;
            }
        }
    }

    static boolean isAllDigits(String s)
    {
        if (s == null || s.length() == 0)
            return false;
        else
        {
            for (int i = 0; i < s.length(); i++)
            {
                char c = s.charAt(i);
                if (c < '0' || c > '9')
                    return false;
            }
            return true;
        }
    }

    static boolean isUnsignedDecimal(String s)
    {
        if (s == null || s.length() == 0)
            return false;
        else
        {
            int dotCount = 0;
            int digitCount = 0;
            for (int i = 0; i < s.length(); i++)
            {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9')
                    digitCount++;
                else if (c == '.')
                    dotCount++;
                else
                    return false;
            }
            if (dotCount > 1 || digitCount == 0)
                return false;
            else if (s.charAt(0) == '.' || s.charAt(s.length() - 1) == '.')
                return false;
            else
                return true;
        }
    }

    static boolean isLetters(String s)
    {
        if (s == null || s.trim().length() == 0)
            return false;
        else
        {
            for (int i = 0; i < s.length(); i++)
            {
                char c = s.charAt(i);
                if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == ' '))
                    return false;
            }
            return true;
        }
    }

    static boolean hasLetter(String s)
    {
        if (s == null)
            return false;
        else
        {
            for (int i = 0; i < s.length(); i++)
            {
                char c = s.charAt(i);
                if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))
                    return true;
            }
            return false;
        }
    }

    static int countCharacter(String s, char wanted)
    {
        int count = 0;
        if (s != null)
        {
            for (int i = 0; i < s.length(); i++)
            {
                if (s.charAt(i) == wanted)
                    count++;
            }
        }
        return count;
    }

    static boolean containsSpace(String s)
    {
        if (s == null)
            return false;
        else
        {
            for (int i = 0; i < s.length(); i++)
            {
                if (s.charAt(i) == ' ' || s.charAt(i) == '\t')
                    return true;
            }
            return false;
        }
    }

    static boolean isValidPhone(String phone)
    {
        if (phone == null)
            return false;
        else if (phone.length() != 10)
            return false;
        else if (!isAllDigits(phone))
            return false;
        else if (phone.charAt(0) < '6' || phone.charAt(0) > '9')
            return false;
        else
        {
            int zeroCount = 0;
            int trailingZeros = 0;
            boolean allSame = true;
            char firstDigit = phone.charAt(0);

            for (int i = 0; i < phone.length(); i++)
            {
                if (phone.charAt(i) == '0')
                    zeroCount++;

                if (phone.charAt(i) != firstDigit)
                    allSame = false;
            }

            for (int i = phone.length() - 1; i >= 0; i--)
            {
                if (phone.charAt(i) == '0')
                    trailingZeros++;
                else
                    break;
            }

            if (zeroCount == 10)
                return false;
            else if (allSame)
                return false;
            else if (trailingZeros >= 4)
                return false;
            else
                return true;
        }
    }

    static boolean isValidEmail(String email)
    {
        if (email == null || email.length() == 0)
            return false;
        else if (email.length() > 100)
            return false;
        else if (!email.equals(email.toLowerCase()))
            return false;
        else if (containsSpace(email))
            return false;
        else if (countCharacter(email, '@') != 1)
            return false;
        else if (countCharacter(email, '.') != 1)
            return false;
        else if (!email.endsWith(".com"))
            return false;
        else
        {
            int at = email.indexOf('@');
            int dot = email.indexOf('.');
            if (at <= 0)
                return false;
            else if (dot <= at + 1)
                return false;
            else
            {
                for (int i = 0; i < at; i++)
                {
                    char c = email.charAt(i);
                    if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_'))
                        return false;
                }
                for (int i = at + 1; i < dot; i++)
                {
                    char c = email.charAt(i);
                    if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')))
                        return false;
                }
                return true;
            }
        }
    }

    static String readName()
    {
        return readName("Enter Name: ");
    }

    static String readName(String prompt)
    {
        while (true)
        {
            System.out.print(prompt);
            String name = sc.nextLine().trim();
            if (name.length() == 0)
                System.out.println(">> Name cannot be empty!");
            else if (name.length() > 50)
                System.out.println(">> Name too long! Max 50 characters.");
            else if (!isLetters(name))
                System.out.println(">> Name must contain letters and spaces only!");
            else
                return name;
        }
    }

    static int readAge()
    {
        return readAge("Enter Age: ");
    }

    static int readAge(String prompt)
    {
        while (true)
        {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!isAllDigits(input))
                System.out.println(">> Age must be a whole number!");
            else if (input.length() > 3)
                System.out.println(">> Invalid age! Enter between 1 and 100.");
            else
            {
                int age = Integer.parseInt(input);
                if (age < 1 || age > 100)
                    System.out.println(">> Invalid age! Enter between 1 and 100.");
                else
                    return age;
            }
        }
    }

    static int readPositiveId(String prompt)
    {
        while (true)
        {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!isAllDigits(input))
                System.out.println(">> ID must contain digits only!");
            else if (input.length() > 10)
                System.out.println(">> ID number is too large!");
            else
            {
                try
                {
                    int value = Integer.parseInt(input);
                    if (value <= 0)
                        System.out.println(">> ID must be greater than zero!");
                    else
                        return value;
                }
                catch (Exception e)
                {
                    System.out.println(">> ID number is too large!");
                }
            }
        }
    }

    static String readPhone(String prompt)
    {
        while (true)
        {
            System.out.print(prompt);
            String phone = sc.nextLine().trim();
            if (phone.length() == 0)
                System.out.println(">> Phone cannot be empty!");
            else if (phone.length() > 10)
                System.out.println(">> Phone number cannot be more than 10 digits!");
            else if (phone.length() < 10)
                System.out.println(">> Phone must be exactly 10 digits!");
            else if (!isAllDigits(phone))
                System.out.println(">> Phone must contain digits only!");
            else if (phone.charAt(0) < '6' || phone.charAt(0) > '9')
                System.out.println(">> Phone must start with 6, 7, 8 or 9!");
            else if (!isValidPhone(phone))
                System.out.println(">> Phone cannot contain the same digit 10 times, all zeros, or end with four or more zeros!");
            else
                return phone;
        }
    }

    static String readEmail(String prompt)
    {
        while (true)
        {
            System.out.print(prompt);
            String email = sc.nextLine().trim();
            if (email.length() == 0)
                System.out.println(">> Email cannot be empty!");
            else if (email.length() > 100)
                System.out.println(">> Email too long! Max 100 characters.");
            else if (!email.equals(email.toLowerCase()))
                System.out.println(">> Email must be in lowercase only!");
            else if (containsSpace(email))
                System.out.println(">> Email cannot contain spaces!");
            else if (countCharacter(email, '@') != 1)
                System.out.println(">> Email must contain exactly one '@'!");
            else if (countCharacter(email, '.') != 1)
                System.out.println(">> Email must contain exactly one dot (.)!");
            else if (!email.endsWith(".com"))
                System.out.println(">> Email must end with '.com'!");
            else if (!isValidEmail(email))
                System.out.println(">> Enter a valid email such as name@example.com!");
            else
                return email;
        }
    }

    static double readNonNegativeAmount(String prompt)
    {
        while (true)
        {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (input.length() > 0 && input.charAt(0) == '-')
                System.out.println(">> Amount cannot be negative!");
            else if (!isUnsignedDecimal(input))
                System.out.println(">> Enter numbers only (for example 500 or 500.50)!");
            else
            {
                try
                {
                    double amount = Double.parseDouble(input);
                    if (Double.isNaN(amount) || Double.isInfinite(amount))
                        System.out.println(">> Amount must be a normal number!");
                    else if (amount > 10000000)
                        System.out.println(">> Amount is too large! Maximum is Rs. 10000000.");
                    else
                        return amount;
                }
                catch (Exception e)
                {
                    System.out.println(">> Amount number is too large!");
                }
            }
        }
    }

    static boolean isValidDate(String d)
    {
        if (d == null || d.length() != 10)
            return false;
        else if (d.charAt(4) != '-' || d.charAt(7) != '-')
            return false;
        else
        {
            String y = d.substring(0, 4);
            String m = d.substring(5, 7);
            String day = d.substring(8, 10);
            if (!isAllDigits(y) || !isAllDigits(m) || !isAllDigits(day))
                return false;
            else
            {
                int yy = Integer.parseInt(y);
                int mm = Integer.parseInt(m);
                int dd = Integer.parseInt(day);
                if (yy < 1 || mm < 1 || mm > 12 || dd < 1)
                    return false;
                else
                {
                    int maxDay;
                    if (mm == 4 || mm == 6 || mm == 9 || mm == 11)
                        maxDay = 30;
                    else if (mm == 2)
                    {
                        boolean leap;
                        if (yy % 400 == 0)
                            leap = true;
                        else if (yy % 100 == 0)
                            leap = false;
                        else if (yy % 4 == 0)
                            leap = true;
                        else
                            leap = false;

                        if (leap)
                            maxDay = 29;
                        else
                            maxDay = 28;
                    }
                    else
                        maxDay = 31;

                    if (dd > maxDay)
                        return false;
                    else
                        return true;
                }
            }
        }
    }

    static boolean isValidTime(String t)
    {
        if (t == null || t.length() != 5)
            return false;
        else if (t.charAt(2) != ':')
            return false;
        else
        {
            String h = t.substring(0, 2);
            String m = t.substring(3, 5);
            if (!isAllDigits(h) || !isAllDigits(m))
                return false;
            else
            {
                int hh = Integer.parseInt(h);
                int mm = Integer.parseInt(m);
                if (hh < 0 || hh > 23)
                    return false;
                else if (mm < 0 || mm > 59)
                    return false;
                else
                    return true;
            }
        }
    }

    static String readDate()
    {
        while (true)
        {
            System.out.print("Enter Date (yyyy-mm-dd): ");
            String date = sc.nextLine().trim();
            if (!isValidDate(date))
                System.out.println(">> Invalid calendar date! Use yyyy-mm-dd (for example 2026-08-15).");
            else if (!date.substring(0, 4).equals("2026"))
                System.out.println(">> Appointment year must be 2026 only!");
            else
            {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                String today = sdf.format(new java.util.Date());
                if (date.compareTo(today) < 0)
                    System.out.println(">> Backdated appointments are not allowed!");
                else
                    return date;
            }
        }
    }

    static String readTime()
    {
        while (true)
        {
            System.out.print("Enter Time (hh:mm): ");
            String time = sc.nextLine().trim();
            if (!isValidTime(time))
                System.out.println(">> Invalid time! Use 24-hour hh:mm (for example 14:30).");
            else
                return time;
        }
    }

    static String[] readAppointmentSchedule()
    {
        while (true)
        {
            String date = readDate();
            String time = readTime();
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm");
            String now = sdf.format(new java.util.Date());
            String selected = date + " " + time;
            if (selected.compareTo(now) < 0)
                System.out.println(">> The selected time has already passed. Enter a future time.");
            else
                return new String[] {date, time};
        }
    }

    // Book Appointment keeps the original flow: name -> typed disease -> date -> time -> email.
    static String readAppointmentDisease()
    {
        while (true)
        {
            System.out.print("Enter Disease: ");
            String disease = sc.nextLine().trim();
            if (disease.length() == 0)
                System.out.println(">> Disease cannot be empty!");
            else if (disease.length() > 100)
                System.out.println(">> Disease too long! Max 100 characters.");
            else if (!isLetters(disease))
                System.out.println(">> Disease must contain letters and spaces only!");
            else
                return disease;
        }
    }

    // Numbered disease menu is used by Register as Patient and Emergency only.
    static String readDisease(boolean isEmergency)
    {
        String[] menu;
        if (isEmergency)
            menu = emergencyDiseases;
        else
            menu = normalDiseases;

        while (true)
        {
            if (isEmergency)
                System.out.println("\n----- SELECT EMERGENCY DISEASE -----");
            else
                System.out.println("\n---------- SELECT DISEASE ----------");

            for (int i = 0; i < menu.length; i++)
                System.out.println(" " + (i + 1) + ". " + menu[i]);
            System.out.println(" 7. Other");
            System.out.print("Enter disease choice (1-7): ");

            String input = sc.nextLine().trim();
            if (!isAllDigits(input))
                System.out.println(">> Choice must be a number from 1 to 7!");
            else if (input.length() != 1)
                System.out.println(">> Invalid choice! Enter one number from 1 to 7.");
            else
            {
                int choice = Integer.parseInt(input);
                if (choice >= 1 && choice <= 6)
                    return menu[choice - 1];
                else if (choice == 7)
                {
                    System.out.print("Enter Other Disease: ");
                    String other = sc.nextLine().trim();
                    if (other.length() == 0)
                        System.out.println(">> Disease cannot be empty!");
                    else if (other.length() > 100)
                        System.out.println(">> Disease too long! Max 100 characters.");
                    else if (!isLetters(other))
                        System.out.println(">> Disease must contain letters and spaces only!");
                    else if (other.equalsIgnoreCase("Dead"))
                        System.out.println(">> 'Dead' is not a valid disease! Enter a real disease.");
                    else if (isEmergency && (other.toLowerCase().indexOf("fever") >= 0
                            || other.toLowerCase().indexOf("diabet") >= 0
                            || other.toLowerCase().indexOf("diabit") >= 0))
                        System.out.println(">> Fever and Diabetes are not accepted as emergency cases. Use Normal Checkup.");
                    else
                    {
                        // The user's rule: every option-7 disease goes to a common doctor.
                        diseaseMap.put(other.toLowerCase(), "General Physician");
                        return other;
                    }
                }
                else
                    System.out.println(">> Invalid choice! Enter a number from 1 to 7.");
            }
        }
    }


    static void viewDoctors()
    {
        System.out.println("\n----- DOCTOR LIST -----");
        System.out.printf("%-4s %-20s %-20s %-5s%n", "No.", "Name", "Field", "Exp");
        System.out.println("-------------------------------------------------------");

        ArrayList<Doctor> sorted = new ArrayList<Doctor>(doctorList);
        Collections.sort(sorted, new Comparator<Doctor>()
        {
            public int compare(Doctor a, Doctor b)
            {

                int fieldResult = a.specialization.compareToIgnoreCase(b.specialization);
                if (fieldResult != 0)
                    return fieldResult;
                else
                {
                    if (a.experience < b.experience)
                        return 1;
                    else if (a.experience > b.experience)
                        return -1;
                    else
                        return a.name.compareToIgnoreCase(b.name);
                }
            }
        });

        int sno = 1;
        for (Doctor d : sorted)
        {
            System.out.printf("%-4d %-20s %-20s %-5d%n",
                    sno++, d.name, d.specialization, d.experience);
        }
    }

    // ====================================================================
    //   NORMAL CHECKUP: REGISTER PATIENT (full validation via Patient.read)
    // ====================================================================
    static void registerPatient()
    {
        Patient p = new Patient();
        p.read();
        try
        {
            String sql = "INSERT INTO patient(name,age,gender,phone,email,address,blood_group,disease)"
                    + " VALUES(?,?,?,?,?,?,?,?)";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, p.name);
            ps.setInt(2, p.age);
            ps.setString(3, p.gender);
            ps.setString(4, p.phone);
            ps.setString(5, p.email);
            ps.setString(6, p.address);
            ps.setString(7, p.bloodGroup);
            ps.setString(8, p.disease);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) p.patientId = rs.getInt(1);
            patientList.add(p);
            patientMap.put(p.patientId, p);
            System.out.println(">> Registered! Your Patient ID = " + p.patientId);
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ====================================================================
    //   NORMAL CHECKUP: BOOK APPOINTMENT (doctor auto-assigned by disease)
    // ====================================================================
    static void bookAppointment()
    {
        String name = readName("Enter Your Name: ");
        Patient p = getPatientByName(name);
        if (p == null)
        {
            System.out.println(">> Patient not found. Please Register first.");
            return;
        }
        // The entered disease must match the disease saved during registration.
        if (p.disease == null || p.disease.trim().length() == 0)
        {
            System.out.println(">> No registered disease found. Please update your patient data first.");
            return;
        }

        String disease;
        while (true)
        {
            String enteredDisease = readAppointmentDisease();
            if (!enteredDisease.equalsIgnoreCase(p.disease))
                System.out.println(">> Disease does not match your registered disease! Registered Disease: "
                        + p.disease);
            else
            {
                disease = p.disease;
                break;
            }
        }

        String spec = specializationForDisease(disease);
        Doctor d = findAvailableDoctorBySpecialization(spec);
        if (d == null)
        {
            System.out.println(">> All doctors for " + spec + " are already assigned to patients.");
            return;
        }
        String[] schedule = readAppointmentSchedule();
        String date = schedule[0];
        String time = schedule[1];

        try
        {
            String sql = "INSERT INTO appointment(patient_id,doctor_id,app_date,app_time,status) VALUES(?,?,?,?,?)";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setInt(1, p.patientId);
            ps.setInt(2, d.doctorId);
            ps.setString(3, date);
            ps.setString(4, time);
            ps.setString(5, "Booked");
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            Appointment a = new Appointment(0, p.patientId, d.doctorId, date, time, "Booked");
            if (rs.next()) a.appointmentId = rs.getInt(1);
            appointmentList.add(a);

            System.out.println(">> Appointment booked! ID = " + a.appointmentId);
            System.out.println("   Assigned Doctor : " + d.name + " (" + d.specialization + ")");
            sendEmailNotification(p, d, date, time);
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ----- EMAIL NOTIFICATION (pure Java, simulated) -----
    static void sendEmailNotification(Patient p, Doctor d, String date, String time)
    {
        System.out.println("\n========================================");
        System.out.println("            EMAIL NOTIFICATION          ");
        System.out.println("========================================");
        String to = (p.email != null && p.email.length() > 0) ? p.email : p.name;
        System.out.println("To      : " + to);
        System.out.println("Subject : Appointment Confirmed");
        System.out.println("----------------------------------------");
        System.out.println("Dear " + p.name + ",");
        System.out.println("Your appointment with " + d.name + " (" + d.specialization + ")");
        System.out.println("has been BOOKED on " + date + " at " + time + ".");
        System.out.println("Please arrive 10 minutes early. Thank you!");
        System.out.println("----------------------------------------");
        System.out.println("Regards, HealthCare Management System");
        System.out.println("========================================");
    }

    // ====================================================================
    //   NORMAL CHECKUP: UPDATE MY DATA (by name, full validation)
    // ====================================================================
    static void updateMyData()
    {
        String name = readName("Enter Your Name: ");
        Patient existing = getPatientByName(name);
        if (existing == null)
        {
            System.out.println(">> Patient not found.");
            return;
        }
        System.out.println(">> Enter your updated details:");
        Patient p = new Patient();
        p.read(); // full validation carried over
        try
        {
            String sql = "UPDATE patient SET name=?,age=?,gender=?,phone=?,email=?,address=?,blood_group=?,disease=?"
                    + " WHERE patient_id=?";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql);
            ps.setString(1, p.name);
            ps.setInt(2, p.age);
            ps.setString(3, p.gender);
            ps.setString(4, p.phone);
            ps.setString(5, p.email);
            ps.setString(6, p.address);
            ps.setString(7, p.bloodGroup);
            ps.setString(8, p.disease);
            ps.setInt(9, existing.patientId);
            int rows = ps.executeUpdate();
            if (rows > 0)
            {
                p.patientId = existing.patientId;
                patientMap.put(existing.patientId, p);
                for (int i = 0; i < patientList.size(); i++)
                    if (patientList.get(i).patientId == existing.patientId) patientList.set(i, p);
                System.out.println(">> Your data updated successfully!");
            }
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ====================================================================
    //   EMERGENCY (name + disease -> doctor auto assigned, walk-in patient)
    // ====================================================================
    static void emergency()
    {
        String name = readName();
        int age = readAge();
        String disease = readDisease(true);
        String spec = specializationForDisease(disease);
        Doctor d = findAvailableDoctorBySpecialization(spec);

        int pid = 0;
        try
        {
            // create a walk-in patient (name + age + disease)
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "INSERT INTO patient(name,age,disease) VALUES(?,?,?)", PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setInt(2, age);
            ps.setString(3, disease);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) pid = rs.getInt(1);

            Patient wp = new Patient(pid, name, age, null, null, null, null, null, disease);
            patientList.add(wp);
            patientMap.put(pid, wp);
        }
        catch (Exception e) { e.printStackTrace(); return; }

        System.out.println("\n==================== EMERGENCY ====================");
        System.out.println(" Patient : " + name + "  (Age: " + age + ")");
        System.out.println(" Disease : " + disease);
        if (d != null)
        {
            System.out.println(" Assigned: " + d.name + " (" + d.specialization + ")");
            try
            {
                PreparedStatement ps = DBConnection.con.prepareStatement(
                        "INSERT INTO appointment(patient_id,doctor_id,app_date,app_time,status) "
                                + "VALUES (?, ?, CURDATE(), 'IMMEDIATE', 'Emergency')",
                        PreparedStatement.RETURN_GENERATED_KEYS);
                ps.setInt(1, pid);
                ps.setInt(2, d.doctorId);
                ps.executeUpdate();

                int appointmentId = 0;
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next())
                    appointmentId = rs.getInt(1);
                else
                    appointmentId = 0;

                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                String today = sdf.format(new java.util.Date());
                Appointment emergencyAppointment = new Appointment(
                        appointmentId, pid, d.doctorId, today, "IMMEDIATE", "Emergency");
                appointmentList.add(emergencyAppointment);
            }
            catch (Exception e) { e.printStackTrace(); }
        }
        else
        {
            System.out.println(" Assigned: No specialist available -> general emergency care.");
        }
        System.out.println(">> Please proceed to emergency care IMMEDIATELY.");
        System.out.println("==================================================");
    }

    // ====================================================================
    //   PATIENT: CANCEL MY APPOINTMENT
    // ====================================================================
    static void showPatientAppointments(int patientId)
    {
        System.out.println("\n----- YOUR APPOINTMENTS -----");
        System.out.printf("%-6s %-14s %-8s %-12s %-22s%n", "AppID", "Date", "Time", "Status", "Doctor");
        try
        {
            String sql = "SELECT a.appointment_id, a.app_date, a.app_time, a.status, d.name, d.specialization "
                    + "FROM appointment a JOIN doctor d ON a.doctor_id = d.doctor_id "
                    + "WHERE a.patient_id = ?";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql);
            ps.setInt(1, patientId);
            ResultSet rs = ps.executeQuery();
            boolean found = false;
            while (rs.next())
            {
                found = true;
                System.out.printf("%-6d %-14s %-8s %-12s %-22s%n",
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5) + " (" + rs.getString(6) + ")");
            }
            if (!found) System.out.println(">> No appointments found.");
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    static void cancelMyAppointment()
    {
        String name = readName("Enter Your Name: ");
        Patient p = getPatientByName(name);
        if (p == null) { System.out.println(">> Patient not found."); return; }
        showPatientAppointments(p.patientId);
        int aid = readPositiveId("\nEnter Appointment ID to cancel: ");
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "UPDATE appointment SET status='Cancelled' "
                            + "WHERE appointment_id=? AND patient_id=? AND status='Booked'");
            ps.setInt(1, aid);
            ps.setInt(2, p.patientId);
            int rows = ps.executeUpdate();
            if (rows > 0)
            {
                for (Appointment a : appointmentList) if (a.appointmentId == aid) a.status = "Cancelled";
                System.out.println(">> Appointment cancelled. Doctor is now free.");
            }
            else System.out.println(">> Only your active Booked appointment can be cancelled.");
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ====================================================================
    //   PATIENT: RESCHEDULE MY APPOINTMENT
    // ====================================================================
    static void rescheduleMyAppointment()
    {
        String name = readName("Enter Your Name: ");
        Patient p = getPatientByName(name);
        if (p == null) { System.out.println(">> Patient not found."); return; }
        showPatientAppointments(p.patientId);
        int aid = readPositiveId("\nEnter Appointment ID to reschedule: ");
        String[] schedule = readAppointmentSchedule();
        String date = schedule[0];
        String time = schedule[1];
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "UPDATE appointment SET app_date=?, app_time=? "
                            + "WHERE appointment_id=? AND patient_id=? AND status='Booked'");
            ps.setString(1, date);
            ps.setString(2, time);
            ps.setInt(3, aid);
            ps.setInt(4, p.patientId);
            int rows = ps.executeUpdate();
            if (rows > 0)
            {
                for (Appointment a : appointmentList)
                    if (a.appointmentId == aid) { a.date = date; a.time = time; }
                System.out.println(">> Appointment rescheduled to " + date + " " + time);
            }
            else System.out.println(">> Only your active Booked appointment can be rescheduled.");
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ====================================================================
    //   PATIENT: DOWNLOAD TREATMENT SUMMARY (JOIN patient+appointment+bill)
    // ====================================================================
    static void downloadTreatmentSummary()
    {
        String name = readName("Enter Your Name: ");
        Patient p = getPatientByName(name);
        if (p == null) { System.out.println(">> Patient not found."); return; }

        // ----- EMERGENCY PATIENT? -> show short summary only -----
        boolean emergency = false;
        String emrDoctor = null;
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "SELECT d.name FROM appointment a JOIN doctor d ON a.doctor_id = d.doctor_id "
                            + "WHERE a.patient_id = ? AND a.status = 'Emergency'");
            ps.setInt(1, p.patientId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) { emergency = true; emrDoctor = rs.getString(1); }
        }
        catch (Exception e) { e.printStackTrace(); }

        if (emergency)
        {
            // payment done or not? (does a bill exist for this patient)
            boolean paid = false;
            try
            {
                PreparedStatement ps = DBConnection.con.prepareStatement(
                        "SELECT bill_id FROM billing WHERE patient_id = ?");
                ps.setInt(1, p.patientId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) paid = true;
            }
            catch (Exception e) { e.printStackTrace(); }

            System.out.println("\n========================================");
            System.out.println("       EMERGENCY TREATMENT SUMMARY      ");
            System.out.println("========================================");
            System.out.println(" Name           : " + p.name);
            System.out.println(" Disease        : " + p.disease);
            System.out.println(" Doctor Assigned: " + (emrDoctor != null ? emrDoctor : "N/A"));
            System.out.println(" Payment        : " + (paid ? "Done" : "Not Done"));
            System.out.println("========================================");
            return;
        }

        // ----- NORMAL PATIENT -> full summary -----
        System.out.println("\n========================================");
        System.out.println("          TREATMENT SUMMARY             ");
        System.out.println("========================================");
        System.out.println(" Name       : " + p.name);
        System.out.println(" Gender     : " + p.gender);
        System.out.println(" Blood Group: " + p.bloodGroup);
        System.out.println(" Disease    : " + p.disease);
        System.out.println("----------------------------------------");
        System.out.println(" APPOINTMENTS:");
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "SELECT a.appointment_id, a.app_date, a.app_time, a.status, d.name, d.specialization "
                            + "FROM appointment a JOIN doctor d ON a.doctor_id = d.doctor_id WHERE a.patient_id = ?");
            ps.setInt(1, p.patientId);
            ResultSet rs = ps.executeQuery();
            boolean any = false;
            while (rs.next())
            {
                any = true;
                System.out.println("  #" + rs.getInt(1) + " | " + rs.getString(2) + " " + rs.getString(3)
                        + " | " + rs.getString(4) + " | " + rs.getString(5) + " (" + rs.getString(6) + ")");
            }
            if (!any) System.out.println("  (none)");
        }
        catch (Exception e) { e.printStackTrace(); }
        System.out.println("----------------------------------------");
        System.out.println(" BILLS:");
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "SELECT bill_id, total, bill_date FROM billing WHERE patient_id = ?");
            ps.setInt(1, p.patientId);
            ResultSet rs = ps.executeQuery();
            boolean any = false;
            while (rs.next())
            {
                any = true;
                System.out.println("  Bill #" + rs.getInt(1) + " | " + rs.getString(3)
                        + " | Total Rs. " + rs.getDouble(2));
            }
            if (!any) System.out.println("  (none)");
        }
        catch (Exception e) { e.printStackTrace(); }
        System.out.println("========================================");
        System.out.println(">> Treatment summary printed to console.");
    }

    // ====================================================================
    //   ADMIN: FREE A DOCTOR (mark appointment Done -> doctor free)
    // ====================================================================
    static void completeAppointment()
    {
        System.out.println("\n----- ACTIVE APPOINTMENTS -----");
        System.out.printf("%-6s %-14s %-8s %-12s %-20s%n", "AppID", "Date", "Time", "Status", "Doctor");
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "SELECT a.appointment_id, a.app_date, a.app_time, a.status, d.name "
                            + "FROM appointment a JOIN doctor d ON a.doctor_id = d.doctor_id "
                            + "WHERE a.status='Booked' OR a.status='Emergency'");
            ResultSet rs = ps.executeQuery();
            boolean any = false;
            while (rs.next())
            {
                any = true;
                System.out.printf("%-6d %-14s %-8s %-12s %-20s%n",
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5));
            }
            if (!any) { System.out.println(">> No active appointments. All doctors are free."); return; }
        }
        catch (Exception e) { e.printStackTrace(); return; }

        int aid = readPositiveId("\nEnter Appointment ID to mark COMPLETED: ");
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "UPDATE appointment SET status='Completed' WHERE appointment_id=? "
                            + "AND (status='Booked' OR status='Emergency')");
            ps.setInt(1, aid);
            int rows = ps.executeUpdate();
            if (rows > 0)
            {
                for (Appointment a : appointmentList) if (a.appointmentId == aid) a.status = "Completed";
                System.out.println(">> Appointment marked Completed. Doctor is now free for new patients.");
            }
            else System.out.println(">> Appointment not found or it is already closed.");
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ====================================================================
    //   ADMIN: VIEW EMERGENCY CASES LOG (3-table JOIN)
    // ====================================================================
    static void viewEmergencyCases()
    {
        System.out.println("\n----- EMERGENCY CASES LOG -----");
        System.out.printf("%-6s %-15s %-12s %-20s %-14s%n", "AppID", "Patient", "Disease", "Doctor", "Date");
        try
        {
            String sql = "SELECT a.appointment_id, p.name, p.disease, d.name, a.app_date "
                    + "FROM appointment a "
                    + "JOIN patient p ON a.patient_id = p.patient_id "
                    + "JOIN doctor d ON a.doctor_id = d.doctor_id "
                    + "WHERE a.status = 'Emergency'";
            PreparedStatement ps = DBConnection.con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            boolean any = false;
            while (rs.next())
            {
                any = true;
                System.out.printf("%-6d %-15s %-12s %-20s %-14s%n",
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5));
            }
            if (!any) System.out.println(">> No emergency cases recorded.");
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ====================================================================
    //   ADMIN: REVENUE REPORT (aggregate SUM/COUNT/AVG + GROUP BY)
    // ====================================================================
    static void revenueReport()
    {
        System.out.println("\n================ REVENUE REPORT ================");
        java.text.SimpleDateFormat rpt = new java.text.SimpleDateFormat("EEEE, dd-MM-yyyy HH:mm:ss");
        System.out.println(" Generated on   : " + rpt.format(new java.util.Date()));
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement(
                    "SELECT COUNT(*) AS cnt, SUM(total) AS total, AVG(total) AS avg FROM billing");
            ResultSet rs = ps.executeQuery();
            if (rs.next())
            {
                System.out.println(" Total Bills Generated : " + rs.getInt("cnt"));
                System.out.println(" Total Revenue         : Rs. " + rs.getDouble("total"));
                System.out.println(" Average Bill Amount   : Rs. " + rs.getDouble("avg"));
            }
            System.out.println("-----------------------------------------------");
            System.out.println(" Revenue by Doctor:");
            String sql2 = "SELECT d.name, COUNT(b.bill_id) AS b, SUM(b.total) AS rev "
                    + "FROM billing b JOIN doctor d ON b.doctor_id = d.doctor_id "
                    + "GROUP BY d.doctor_id, d.name ORDER BY rev DESC";
            PreparedStatement ps2 = DBConnection.con.prepareStatement(sql2);
            ResultSet rs2 = ps2.executeQuery();
            boolean any = false;
            while (rs2.next())
            {
                any = true;
                System.out.println("   " + rs2.getString(1) + "  -  " + rs2.getInt(2)
                        + " bills,  Rs. " + rs2.getDouble(3));
            }
            if (!any) System.out.println("   (no bills yet)");
        }
        catch (Exception e) { e.printStackTrace(); }
        System.out.println("===============================================");
    }

    // ====================================================================
    //   DATA LOADING
    // ====================================================================
    static void loadPatients()
    {
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement("SELECT * FROM patient");
            ResultSet rs = ps.executeQuery();
            while (rs.next())
            {
                Patient p = new Patient(
                        rs.getInt("patient_id"), rs.getString("name"), rs.getInt("age"),
                        rs.getString("gender"), rs.getString("phone"), rs.getString("email"),
                        rs.getString("address"), rs.getString("blood_group"), rs.getString("disease"));
                patientList.add(p);
                patientMap.put(p.patientId, p);
            }
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    static void loadDoctors()
    {
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement("SELECT * FROM doctor");
            ResultSet rs = ps.executeQuery();
            while (rs.next())
            {
                Doctor d = new Doctor(
                        rs.getInt("doctor_id"), rs.getString("name"), rs.getString("specialization"),
                        rs.getString("phone"), rs.getString("email"), rs.getInt("experience"));
                doctorList.add(d);
                doctorMap.put(d.doctorId, d);
            }
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    static void loadAppointments()
    {
        try
        {
            PreparedStatement ps = DBConnection.con.prepareStatement("SELECT * FROM appointment");
            ResultSet rs = ps.executeQuery();
            while (rs.next())
            {
                Appointment a = new Appointment(
                        rs.getInt("appointment_id"), rs.getInt("patient_id"), rs.getInt("doctor_id"),
                        rs.getString("app_date"), rs.getString("app_time"), rs.getString("status"));
                appointmentList.add(a);
            }
        }
        catch (Exception e) { e.printStackTrace(); }
    }

    // ====================================================================
    //   HEADER PRINTER
    // ====================================================================
    static void printDoctorHeader()
    {
        System.out.printf("%-20s %-20s %-5s%n", "Name", "Field (Specialization)", "Exp");
        System.out.println("---------------------------------------------------");
    }
}
