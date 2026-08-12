import java.util.*;

public class Doctor
{
    int    doctorId;
    String name;
    String specialization;
    String phone;
    String email;
    int    experience;

    public Doctor() {}

    public Doctor(int doctorId, String name, String specialization,
                  String phone, String email, int experience)
    {
        this.doctorId       = doctorId;
        this.name           = name;
        this.specialization = specialization;
        this.phone          = phone;
        this.email          = email;
        this.experience     = experience;
    }

    // ---------- pure java helpers (no regex) ----------
    boolean isLetters(String s)
    {
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == ' '))
                return false;
        }
        return true;
    }

    boolean isAllDigits(String s)
    {
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);
            if (c < '0' || c > '9')
                return false;
        }
        return true;
    }

    public void read()
    {
        Scanner sc = new Scanner(System.in);

        // ----- NAME : letters only, not empty, max 50 -----
        while (true)
        {
            System.out.print("Enter Name           : ");
            name = sc.nextLine().trim();
            if (name.isEmpty())            System.out.println(">> Name cannot be empty or spaces only!");
            else if (name.length() > 50)   System.out.println(">> Name too long! Max 50 characters.");
            else if (!isLetters(name))     System.out.println(">> Name must be a string (letters only)!");
            else break;
        }

        // ----- SPECIALIZATION : must be from the valid list -----
        String[] specs = {"General Physician", "Cardiologist", "Orthopedic", "Dermatologist",
                "Neurologist", "ENT Specialist", "Pediatrician", "Psychiatrist",
                "Gynecologist", "Dentist"};
        while (true)
        {
            System.out.print("Enter Specialization (e.g. General Physician, Cardiologist, Orthopedic): ");
            specialization = sc.nextLine();
            boolean ok = false;
            for (int i = 0; i < specs.length; i++)
            {
                if (specialization.equalsIgnoreCase(specs[i]))
                {
                    specialization = specs[i];
                    ok = true;
                    break;
                }
            }
            if (ok) break;
            else System.out.println(">> Invalid specialization! Use: General Physician, Cardiologist, "
                    + "Orthopedic, Dermatologist, Neurologist, ENT Specialist, "
                    + "Pediatrician, Psychiatrist, Gynecologist, Dentist.");
        }

        // ----- PHONE : exactly 10 digits -----
        while (true)
        {
            try
            {
                System.out.print("Enter Phone          : ");
                phone = sc.nextLine();
                if (phone.length() > 10)
                    throw new RuntimeException("Phone number cannot be more than 10 digits!");
                if (!isAllDigits(phone))
                {
                    System.out.println(">> Phone must contain digits only!");
                    continue;
                }
                if (phone.length() != 10)
                {
                    System.out.println(">> Phone must be exactly 10 digits!");
                    continue;
                }
                // CHANGE 1: phone cannot be all zeros
                int zeroCount = 0;
                for (int i = 0; i < phone.length(); i++)
                {
                    if (phone.charAt(i) == '0')
                        zeroCount++;
                }
                if (zeroCount == 10)
                {
                    System.out.println(">> Phone number cannot be all zeros!");
                    continue;
                }
                else
                {
                    // CHANGE 2: all ten digits cannot be the same
                    boolean sameNumber = true;
                    for (int i = 1; i < phone.length(); i++)
                    {
                        if (phone.charAt(i) != phone.charAt(0))
                        {
                            sameNumber = false;
                            break;
                        }
                    }
                    if (sameNumber)
                    {
                        System.out.println(">> Phone number cannot contain the same number 10 times!");
                        continue;
                    }
                    else if (!(phone.charAt(0) == '9' && phone.charAt(1) == '8'))
                    {
                        System.out.println(">> Phone number must start with 98!");
                        continue;
                    }
                    else
                    {
                        // original trailing-zero validation
                        int trailingZeros = 0;
                        for (int i = phone.length() - 1; i >= 0; i--)
                        {
                            if (phone.charAt(i) == '0') trailingZeros++;
                            else break;
                        }
                        if (trailingZeros >= 4)
                        {
                            System.out.println(">> Phone number cannot be a few digits followed by zeros!");
                            continue;
                        }
                        else
                            break;
                    }
                }
            }
            catch (RuntimeException e)
            {
                System.out.println(">> " + e.getMessage());
            }
        }

        // ----- EMAIL : strict basic-Java validation (no regex) -----
        while (true)
        {
            System.out.print("Enter Email          : ");
            email = sc.nextLine();

            if (email.isEmpty())
                System.out.println(">> Email cannot be empty!");
            else if (email.length() > 100)
                System.out.println(">> Email too long! Max 100 characters.");
            else if (!email.equals(email.toLowerCase()))
                System.out.println(">> Email must be in lowercase only!");
            else
            {
                int atCount = 0;
                int dotCount = 0;
                boolean hasSpace = false;

                for (int i = 0; i < email.length(); i++)
                {
                    char c = email.charAt(i);
                    if (c == '@')
                        atCount++;
                    else if (c == '.')
                        dotCount++;
                    else if (c == ' ' || c == '\t')
                        hasSpace = true;
                }

                if (atCount != 1)
                    System.out.println(">> Email must contain exactly one '@'!");
                else if (dotCount != 1)
                    System.out.println(">> Email must contain exactly one dot (.)!");
                else if (hasSpace)
                    System.out.println(">> Email cannot contain spaces!");
                else
                {
                    int atPosition = email.indexOf('@');
                    int dotPosition = email.indexOf('.');
                    boolean validLocalPart = true;
                    boolean validDomainPart = true;

                    for (int i = 0; i < atPosition; i++)
                    {
                        char c = email.charAt(i);
                        if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_'))
                            validLocalPart = false;
                    }

                    for (int i = atPosition + 1; i < dotPosition; i++)
                    {
                        char c = email.charAt(i);
                        if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')))
                            validDomainPart = false;
                    }

                    if (atPosition <= 0)
                        System.out.println(">> Email must contain text before '@'!");
                    else if (dotPosition <= atPosition + 1)
                        System.out.println(">> Email must contain a valid domain after '@'!");
                    else if (!email.endsWith(".com"))
                        System.out.println(">> Email must end with '.com'!");
                    else if (!validLocalPart)
                        System.out.println(">> Email name can contain lowercase letters, digits and underscore only!");
                    else if (!validDomainPart)
                        System.out.println(">> Email domain can contain lowercase letters and digits only!");
                    else
                        break;
                }
            }
        }

        // ----- EXPERIENCE : 0 to 60 -----
        while (true)
        {
            try
            {
                System.out.print("Enter Experience(yrs): ");
                experience = Integer.parseInt(sc.nextLine());
                if (experience < 0 || experience > 60)
                    System.out.println(">> Invalid! Enter between 0 and 60.");
                else
                    break;
            }
            catch (Exception e)
            {
                System.out.println(">> Experience must be a number!");
            }
        }
    }

    public void display()
    {
        System.out.printf("%-20s %-20s %-5d%n",
                name, specialization, experience);
    }
}
