const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const ADMIN_UID = "admin_002";
const STUDENT_UID = "student_123";
const OTHER_UID = "student_456";
const BANNED_UID = "banned_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedRolesAndCourse() {
  const ts = nowPast(20000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(OWNER_UID).set({
      userId: OWNER_UID,
      email: "owner@eduu.app",
      name: "EDUU Owner",
      role: "owner",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "admin@eduu.app",
      name: "EDUU Admin",
      role: "admin",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      name: "Rahim Student",
      email: "rahim@eduu.app",
      photoUrl: "",
      phone: "01700000000",
      bio: "SSC Candidate",
      role: "student",
      status: "active",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BANNED_UID).set({
      userId: BANNED_UID,
      name: "Banned User",
      email: "banned@eduu.app",
      role: "student",
      status: "banned",
      banned: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("courses").doc("course_math").set({
      title: "SSC General Math",
      shortDescription: "Complete SSC math syllabus",
      description: "Detailed course covering chapters 1 to 17.",
      category: "SSC",
      thumbnailUrl: "https://example.com/math.jpg",
      features: ["HD Video Classes", "Chapter PDF Notes"],
      lessonCount: 1,
      folderCount: 1,
      sortOrder: 0,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("courses").doc("course_draft").set({
      title: "Draft Course",
      shortDescription: "Hidden",
      description: "Unpublished course",
      category: "HSC",
      thumbnailUrl: "",
      features: [],
      lessonCount: 0,
      folderCount: 0,
      sortOrder: 1,
      published: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("courses").doc("course_math").collection("folders").doc("ch_01").set({
      courseId: "course_math",
      parentId: "",
      title: "Chapter 01: বাস্তব সংখ্যা",
      description: "Real Numbers",
      thumbnailUrl: "",
      sortOrder: 0,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("courses").doc("course_math").collection("lessons").doc("les_01").set({
      courseId: "course_math",
      folderId: "ch_01",
      title: "Real Numbers Intro",
      youtubeUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      youtubeVideoId: "dQw4w9WgXcQ",
      thumbnailUrl: "",
      description: "First lesson",
      sortOrder: 0,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("courses").doc("course_math").collection("materials").doc("pdf_01").set({
      courseId: "course_math",
      folderId: "ch_01",
      title: "Chapter 01 Notes",
      driveUrl: "https://drive.google.com/file/d/abc123XYZ/view",
      description: "Printable notes",
      sortOrder: 0,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users are denied all reads and writes", async () => {
  await seedRolesAndCourse();
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("courses").where("published", "==", true).get());
  await assertFails(db.collection("users").doc(STUDENT_UID).get());
  await assertFails(db.collection("banners").where("active", "==", true).get());
});

test("User profile isolation and privilege escalation prevention", async () => {
  await seedRolesAndCourse();
  const ts = nowPast(2000);
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Cannot register as admin
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      name: "Karim",
      email: "karim@eduu.app",
      role: "admin",
      status: "active",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Can create own profile with role=student, status=active, banned=false
  await assertSucceeds(
    otherDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      name: "Karim",
      email: "karim@eduu.app",
      role: "student",
      status: "active",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot read another user's profile
  await assertFails(otherDb.collection("users").doc(STUDENT_UID).get());

  // Cannot self-ban, change status, or change role
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).update({
      banned: true,
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).update({
      role: "admin",
      updatedAt: nowPast(500),
    })
  );

  // Cannot create self as admin or owner
  await assertFails(
    otherDb.collection("admins").doc(OTHER_UID).set({
      userId: OTHER_UID,
      email: "karim@eduu.app",
      name: "Hacker",
      role: "owner",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Safe self-profile edit succeeds
  await assertSucceeds(
    otherDb.collection("users").doc(OTHER_UID).update({
      name: "Karim Uddin",
      bio: "HSC 2026",
      updatedAt: nowPast(500),
    })
  );
});

test("Owner can manage non-owner admins; regular admin cannot escalate to owner", async () => {
  await seedRolesAndCourse();
  const ts = nowPast(2000);
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // Owner can add an editor
  await assertSucceeds(
    ownerDb.collection("admins").doc(OTHER_UID).set({
      userId: OTHER_UID,
      email: "editor@eduu.app",
      name: "Editor One",
      role: "editor",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner cannot create another 'owner' via client SDK
  await assertFails(
    ownerDb.collection("admins").doc("new_owner").set({
      userId: "new_owner",
      email: "o2@eduu.app",
      name: "Owner Two",
      role: "owner",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular admin cannot create admins
  await assertFails(
    adminDb.collection("admins").doc("rogue_admin").set({
      userId: "rogue_admin",
      email: "r@eduu.app",
      name: "Rogue",
      role: "admin",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Course listing requires published filter for students; enrollment gates content", async () => {
  await seedRolesAndCourse();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const ts = nowPast(2000);

  // Aligned student query succeeds; unfiltered query fails
  await assertSucceeds(studentDb.collection("courses").where("published", "==", true).get());
  await assertFails(studentDb.collection("courses").get());
  await assertFails(studentDb.collection("courses").doc("course_draft").get());

  // Before enrollment: cannot read folders, lessons, or PDFs
  await assertFails(
    studentDb.collection("courses").doc("course_math").collection("folders").where("published", "==", true).get()
  );
  await assertFails(
    studentDb.collection("courses").doc("course_math").collection("lessons").where("published", "==", true).get()
  );

  // Enroll in published course succeeds
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("enrollments").doc("course_math").set({
      userId: STUDENT_UID,
      courseId: "course_math",
      courseTitle: "SSC General Math",
      courseThumbnailUrl: "https://example.com/math.jpg",
      courseCategory: "SSC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot enroll in draft course
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("enrollments").doc("course_draft").set({
      userId: STUDENT_UID,
      courseId: "course_draft",
      courseTitle: "Draft Course",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // After enrollment: can read published folders, lessons, materials
  await assertSucceeds(
    studentDb.collection("courses").doc("course_math").collection("folders").where("published", "==", true).get()
  );
  await assertSucceeds(
    studentDb.collection("courses").doc("course_math").collection("lessons").where("published", "==", true).get()
  );
  await assertSucceeds(
    studentDb.collection("courses").doc("course_math").collection("materials").where("published", "==", true).get()
  );

  // Student can update resume lesson progress only
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("enrollments").doc("course_math").update({
      lastLessonId: "les_01",
      lastLessonTitle: "Real Numbers Intro",
      updatedAt: nowPast(500),
    })
  );

  // Student cannot write courses or folders
  await assertFails(
    studentDb.collection("courses").doc("hacked").set({
      title: "Fake",
      shortDescription: "Fake",
      description: "Fake",
      category: "SSC",
      thumbnailUrl: "",
      features: [],
      lessonCount: 0,
      folderCount: 0,
      sortOrder: 0,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Banned user cannot enroll or read protected course content", async () => {
  await seedRolesAndCourse();
  const ts = nowPast(2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BANNED_UID).collection("enrollments").doc("course_math").set({
      userId: BANNED_UID,
      courseId: "course_math",
      courseTitle: "SSC General Math",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bannedDb = testEnv.authenticatedContext(BANNED_UID).firestore();
  await assertFails(bannedDb.collection("courses").doc("course_math").get());
  await assertFails(
    bannedDb.collection("courses").doc("course_math").collection("folders").where("published", "==", true).get()
  );
  await assertFails(
    bannedDb.collection("courses").doc("course_math").collection("lessons").where("published", "==", true).get()
  );
  await assertFails(
    bannedDb.collection("courses").doc("course_math").collection("materials").where("published", "==", true).get()
  );
});

test("Admin can manage courses, banners, announcements, settings, and ban status", async () => {
  await seedRolesAndCourse();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = nowPast(2000);

  await assertSucceeds(
    adminDb.collection("banners").doc("b_01").set({
      title: "Welcome Banner",
      description: "New SSC Batch",
      imageUrl: "https://example.com/banner.jpg",
      targetType: "COURSE",
      targetValue: "course_math",
      sortOrder: 0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_01").set({
      title: "Live Notice",
      body: "Classes start Sunday.",
      category: "General",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      appName: "EDUU",
      contactEmail: "support@eduu.app",
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("users").doc(STUDENT_UID).update({
      banned: true,
      status: "banned",
      updatedAt: nowPast(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    adminDb.collection("announcements").doc("ann_bad").set({
      title: "Bad Time",
      body: "Future",
      category: "General",
      published: true,
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});
