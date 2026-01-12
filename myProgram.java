public class MyProgram {

    static class Zombie {
        int health;

        Zombie(int health) {
            this.health = health;
        }
    }

    static class WaitingZombie {
        int health;
        int reportDay; // day zombie go clinic

        WaitingZombie(int health, int reportDay) {
            this.health = health;
            this.reportDay = reportDay;
        }
    }

    static class Treatment {
        int releaseDay; // day zombie go back public
        Zombie zombie;

        Treatment(Zombie z, int releaseDay) {
            this.zombie = z;
            this.releaseDay = releaseDay;
        }
    }

    // run 1 sim for 30 days w/ given num of doctors & returns true if no zombie waited more than 7 days before beginning treatment.
    static boolean runSimulation(int doctors, Random rnd) {
        final int DAYS = 30;

        List<Zombie> publicZombies = new ArrayList<>();
        publicZombies.add(new Zombie(100)); // day 1 initial zombie

        PriorityQueue<WaitingZombie> waiting = new PriorityQueue<>(new Comparator<WaitingZombie>() {
            @Override
            public int compare(WaitingZombie a, WaitingZombie b) {
                if (a.health < b.health)
                    return -1;
                if (a.health > b.health)
                    return 1;
                return Integer.compare(a.reportDay, b.reportDay);
            }
        });

        List<Treatment> treatments = new ArrayList<>();

        List<Zombie> toReportTomorrow = new ArrayList<>();
        List<Zombie> toReleaseOnDay = new ArrayList<>();

        for (int day = 1; day <= DAYS; day++) {
            // 1) Release treated zombies whose release day is today (they were added to
            // treatments with releaseDay)
            List<Zombie> releasedToday = new ArrayList<>();
            Iterator<Treatment> tit = treatments.iterator();
            while (tit.hasNext()) {
                Treatment t = tit.next();
                if (t.releaseDay == day) {
                    releasedToday.add(t.zombie);
                    tit.remove();
                }
            }
            // add released to public
            for (Zombie z : releasedToday) {
                // restored to partial health 50
                z.health = 50;
                publicZombies.add(z);
            }

            // 2) Add those who reported yesterday to waiting queue
            for (Zombie z : toReportTomorrow) {
                waiting.add(new WaitingZombie(z.health, day));
            }
            toReportTomorrow.clear();

            // 2b) Check waiting queue for any that already exceeded 7 days waiting before
            // starting treatment
            if (!waiting.isEmpty()) {
                WaitingZombie oldest = waiting.peek();
                if (oldest.reportDay <= day - 8) {
                    return false; // someone waited more than 7 days already
                }
            }

            // 3) Assign doctors to waiting queue (doctors can begin same day)
            int freeDoctors = doctors - treatments.size();
            while (freeDoctors > 0 && !waiting.isEmpty()) {
                WaitingZombie w = waiting.poll();
                int waitDays = day - w.reportDay;
                if (waitDays > 7)
                    return false;

                int treatDays = 1; // default
                if (w.health >= 20 && w.health <= 29)
                    treatDays = 1;
                else if (w.health >= 10 && w.health <= 19)
                    treatDays = 2;
                else if (w.health >= 1 && w.health <= 9)
                    treatDays = 3;
                else {
                    // if health is 0 or negative, skip (shouldn't happen)
                    continue;
                }

                // When treatment finishes at end of day (day + treatDays - 1), zombie is
                // released the next day
                int releaseDay = day + treatDays;
                treatments.add(new Treatment(new Zombie(w.health), releaseDay));
                freeDoctors--;
            }

            // 4) Each public zombie interacts with one citizen
            List<Zombie> newPublicList = new ArrayList<>();
            List<Zombie> infectionsNextDay = new ArrayList<>();

            for (Zombie z : publicZombies) {
                // infection chance is half of its health as percent
                double prob = (z.health / 2.0) / 100.0;
                if (rnd.nextDouble() < prob) {
                    infectionsNextDay.add(new Zombie(100));
                }

                int damage = 10 + rnd.nextInt(31); // 10-40 inclusive
                z.health -= damage;

                if (z.health <= 0) {
                    // eliminated
                    continue;
                }

                if (z.health < 30) {
                    // reports at start of next day
                    toReportTomorrow.add(z);
                } else {
                    newPublicList.add(z);
                }
            }

            // survivors who will continue in public tomorrow = newPublicList +
            // infectionsNextDay
            publicZombies = newPublicList;

            // infections become public the next day -> add to public at start of next day
            // by pushing into toReleaseOnDay or similar
            // We'll add infections as part of start of next loop by attaching them to
            // publicZombies at top of loop
            // To implement that, we simply carry infectionsNextDay into a temporary holder
            // and add them now to toReportTomorrow? No— they should appear in public next
            // day.
            // We'll use toReleaseOnDay to store new infections for next day start.
            toReleaseOnDay = infectionsNextDay;

            // At end of day, prepare for next day's start: add infections to publicZombies
            // at start of next day
            // But since loop increments, we simulate adding them at the beginning of next
            // iteration.

            // Implement adding infections for next day by merging into publicZombies now
            // but marking they just arrive next day.
            // Simpler: just add them to publicZombies now since they won't interact until
            // next loop iteration (we are at end of day)
            publicZombies.addAll(toReleaseOnDay);

            // 5) Before next day, check waiting queue peek for those that will exceed 7
            // days tomorrow: this will be checked at top of next iteration
        }

        // If completed 30 days without any waits >7 days, success
        return true;
    }

    public static void main(String[] args) {
        final int TRIALS = 100000;
        final int MAX_DOCTORS = 200;
        Random rnd = new Random();

        int globalMin = Integer.MAX_VALUE;
        int globalMax = Integer.MIN_VALUE;

        for (int t = 0; t < TRIALS; t++) {
            int required = MAX_DOCTORS;
            for (int d = 1; d <= MAX_DOCTORS; d++) {
                // use a fresh Random with different seed for each simulation
                Random trialRnd = new Random(rnd.nextLong());
                boolean ok = runSimulation(d, trialRnd);
                if (ok) {
                    required = d;
                    break;
                }
            }
            globalMin = Math.min(globalMin, required);
            globalMax = Math.max(globalMax, required);
        }

        System.out.println("Ran " + TRIALS + " trials.");
        System.out.println("Range of minimum required medical staff: min=" + globalMin + ", max=" + globalMax);
    }
}
