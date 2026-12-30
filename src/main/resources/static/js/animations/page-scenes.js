/**
 * Five Distinct Cinematic 3D Scene Configurations — Restaurant Booking System
 *
 * 1. home   (/)        : Floating porcelain plate centerpiece, orbiting cutlery & sky-blue glass orbs
 * 2. menu   (/menu)    : Sculpted ceramic tasting bowl, floating culinary herb leaves & rising translucent steam rings
 * 3. tables (/tables)  : Architectural round bistro tables, glass tabletop reflections & diagonal sunlight shafts
 * 4. about  (/about)   : Brushed champagne-gold/sky chef cloche dome, orbiting culinary rings & warm studio lighting
 * 5. cart   (/cart)    : Calm minimalist porcelain coasters, subtle crossed cutlery accent & soft breathing glass pearls
 */

export function createPageScene(THREE, scene, camera, pageKey, helpers) {
  switch (pageKey) {
    case "menu":
      return buildMenuCulinaryScene(THREE, scene, camera, helpers);
    case "tables":
      return buildTablesInteriorScene(THREE, scene, camera, helpers);
    case "about":
      return buildAboutCraftsmanshipScene(THREE, scene, camera, helpers);
    case "cart":
      return buildCartMinimalScene(THREE, scene, camera, helpers);
    case "home":
    default:
      return buildHomeDiningScene(THREE, scene, camera, helpers);
  }
}

/* ============================================================================
   1. HOME — Cinematic Dining Experience
   ============================================================================ */
function buildHomeDiningScene(THREE, scene, camera, { trackGeo, trackMat }) {
  const ambient = new THREE.AmbientLight(0xe8f6ff, 1.25);
  const key = new THREE.DirectionalLight(0xffffff, 1.65);
  key.position.set(6, 7, 8);
  const rim = new THREE.DirectionalLight(0x62c6f5, 1.2);
  rim.position.set(-7, -3, 5);
  scene.add(ambient, key, rim);

  const porcelainMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xffffff, roughness: 0.2, metalness: 0.08, transparent: true, opacity: 0.82,
  }));
  const glazeRimMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0x1689d8, roughness: 0.18, metalness: 0.26, transparent: true, opacity: 0.78,
  }));
  const silverMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xcbe8fa, roughness: 0.22, metalness: 0.76, transparent: true, opacity: 0.8,
  }));
  const glassOrbMat = trackMat(new THREE.MeshPhysicalMaterial({
    color: 0x62c6f5, roughness: 0.14, metalness: 0.05, transmission: 0.48, transparent: true, opacity: 0.36,
  }));

  const diningGroup = new THREE.Group();
  diningGroup.position.set(3.2, 0.45, -1.8);
  diningGroup.rotation.set(0.58, -0.32, 0.16);

  const plate = new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(2.2, 1.56, 0.16, 48)), porcelainMat);
  const innerWell = new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(1.4, 1.32, 0.19, 40)), porcelainMat);
  innerWell.position.y = 0.02;
  const outerRim = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(2.16, 0.068, 16, 64)), glazeRimMat);
  outerRim.rotation.x = Math.PI / 2;
  outerRim.position.y = 0.07;
  const innerRim = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(1.4, 0.032, 12, 48)), glazeRimMat);
  innerRim.rotation.x = Math.PI / 2;
  innerRim.position.y = 0.11;
  diningGroup.add(plate, innerWell, outerRim, innerRim);

  // Spoon & Fork orbiting gently beside the porcelain plate
  const spoon = new THREE.Group();
  spoon.add(new THREE.Mesh(trackGeo(new THREE.CapsuleGeometry(0.055, 1.65, 6, 12)), silverMat));
  const spoonHead = new THREE.Mesh(trackGeo(new THREE.SphereGeometry(0.28, 20, 14)), silverMat);
  spoonHead.scale.set(0.75, 1.15, 0.32);
  spoonHead.position.y = 1.08;
  spoon.add(spoonHead);
  spoon.position.set(2.85, 0.15, 0.25);
  spoon.rotation.set(0.1, 0, -0.14);
  diningGroup.add(spoon);

  const fork = new THREE.Group();
  fork.add(new THREE.Mesh(trackGeo(new THREE.CapsuleGeometry(0.052, 1.55, 6, 12)), silverMat));
  const neck = new THREE.Mesh(trackGeo(new THREE.BoxGeometry(0.32, 0.1, 0.07)), silverMat);
  neck.position.y = 0.85;
  fork.add(neck);
  [-0.12, -0.04, 0.04, 0.12].forEach((x) => {
    const tine = new THREE.Mesh(trackGeo(new THREE.CapsuleGeometry(0.022, 0.42, 4, 8)), silverMat);
    tine.position.set(x, 1.12, 0);
    fork.add(tine);
  });
  fork.position.set(-2.85, 0.1, 0.25);
  fork.rotation.set(0.1, 0, 0.14);
  diningGroup.add(fork);

  // Secondary smaller floating porcelain saucer on far left depth
  const sidePlate = new THREE.Group();
  sidePlate.add(new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(1.08, 0.78, 0.12, 36)), porcelainMat));
  const sideRim = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(1.05, 0.045, 12, 48)), glazeRimMat);
  sideRim.rotation.x = Math.PI / 2;
  sideRim.position.y = 0.05;
  sidePlate.add(sideRim);
  sidePlate.position.set(-4.7, -1.65, -2.5);
  sidePlate.rotation.set(0.75, 0.4, -0.2);
  scene.add(diningGroup, sidePlate);

  const orbSpecs = [
    { x: -4.8, y: 1.8, z: -2.4, r: 0.58, s: 0.52, p: 0.2 },
    { x: -1.8, y: -2.0, z: -2.0, r: 0.42, s: 0.68, p: 1.6 },
    { x: 0.5, y: 2.3, z: -3.0, r: 0.36, s: 0.6, p: 2.8 },
    { x: 5.2, y: -1.7, z: -2.2, r: 0.5, s: 0.45, p: 4.0 },
  ];
  const orbs = orbSpecs.map((cfg) => {
    const m = new THREE.Mesh(trackGeo(new THREE.SphereGeometry(cfg.r, 24, 24)), glassOrbMat);
    m.position.set(cfg.x, cfg.y, cfg.z);
    scene.add(m);
    return { m, cfg };
  });

  return {
    applyTheme(theme) {
      const dark = theme === "dark";
      ambient.color.setHex(dark ? 0x204769 : 0xeaf7ff);
      ambient.intensity = dark ? 1.05 : 1.3;
      key.intensity = dark ? 1.35 : 1.65;
      rim.color.setHex(dark ? 0x38bdf8 : 0x62c6f5);
      porcelainMat.color.setHex(dark ? 0x1b3754 : 0xffffff);
      porcelainMat.opacity = dark ? 0.62 : 0.82;
      glazeRimMat.color.setHex(dark ? 0x62c6f5 : 0x1689d8);
      silverMat.color.setHex(dark ? 0x9cdfff : 0xb8dcf4);
      glassOrbMat.color.setHex(dark ? 0x38bdf8 : 0x62c6f5);
      glassOrbMat.opacity = dark ? 0.3 : 0.36;
    },
    update(t, px, py, scroll) {
      camera.position.x = Math.sin(t * 0.16) * 0.35 + px * 0.35;
      camera.position.y = 0.35 - scroll * 0.9 - py * 0.22;
      camera.lookAt(0, -scroll * 0.4, -1.6);

      diningGroup.position.y = 0.45 + Math.sin(t * 0.78) * 0.18;
      diningGroup.rotation.y = -0.32 + Math.sin(t * 0.42) * 0.2 + px * 0.25;
      diningGroup.rotation.x = 0.58 + Math.cos(t * 0.34) * 0.08 + py * 0.16;
      spoon.position.y = 0.15 + Math.sin(t * 1.05 + 0.6) * 0.12;
      fork.position.y = 0.1 + Math.cos(t * 1.0 + 1.2) * 0.12;

      sidePlate.position.y = -1.65 + Math.cos(t * 0.65) * 0.16;
      sidePlate.rotation.z = -0.2 + Math.sin(t * 0.35) * 0.12;

      for (const { m, cfg } of orbs) {
        m.position.y = cfg.y + Math.sin(t * cfg.s + cfg.p) * 0.24;
        m.position.x = cfg.x + Math.cos(t * cfg.s * 0.65 + cfg.p) * 0.14;
      }
    },
  };
}

/* ============================================================================
   2. MENU — Culinary Motion (Ceramic Bowl, Floating Herbs & Rising Steam Rings)
   ============================================================================ */
function buildMenuCulinaryScene(THREE, scene, camera, { trackGeo, trackMat }) {
  const ambient = new THREE.AmbientLight(0xf0f9ff, 1.3);
  const warmKey = new THREE.DirectionalLight(0xfff4e0, 1.55);
  warmKey.position.set(5, 7, 6);
  const skyFill = new THREE.DirectionalLight(0x62c6f5, 1.15);
  skyFill.position.set(-6, 2, 5);
  scene.add(ambient, warmKey, skyFill);

  const bowlMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xffffff, roughness: 0.26, metalness: 0.05, side: THREE.DoubleSide, transparent: true, opacity: 0.78,
  }));
  const bowlRimMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0x0ea5e9, roughness: 0.2, metalness: 0.25, transparent: true, opacity: 0.76,
  }));
  const herbMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0x22c55e, roughness: 0.45, metalness: 0.05, transparent: true, opacity: 0.62,
  }));
  const citrusMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xf59e0b, roughness: 0.3, metalness: 0.12, transparent: true, opacity: 0.56,
  }));
  const steamMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xdcf4ff, roughness: 0.65, metalness: 0.0, transparent: true, opacity: 0.24,
  }));

  // Sculpted culinary ceramic tasting bowl (Lathe profile) on top-right horizon
  const bowlPoints = [
    new THREE.Vector2(0.01, 0),
    new THREE.Vector2(0.85, 0),
    new THREE.Vector2(1.45, 0.38),
    new THREE.Vector2(1.78, 0.96),
    new THREE.Vector2(1.84, 1.05),
  ];
  const bowlGroup = new THREE.Group();
  const bowl = new THREE.Mesh(trackGeo(new THREE.LatheGeometry(bowlPoints, 40)), bowlMat);
  const rim = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(1.82, 0.055, 14, 52)), bowlRimMat);
  rim.rotation.x = Math.PI / 2;
  rim.position.y = 1.05;

  // Stylized wooden/ceramic chopsticks resting gracefully at angle
  const stickGeo = trackGeo(new THREE.CylinderGeometry(0.025, 0.048, 3.6, 12));
  const stick1 = new THREE.Mesh(stickGeo, bowlRimMat);
  stick1.position.set(0.15, 1.25, 0.18);
  stick1.rotation.set(0.1, 0.12, 1.48);
  const stick2 = new THREE.Mesh(stickGeo, bowlRimMat);
  stick2.position.set(0.22, 1.28, -0.05);
  stick2.rotation.set(-0.08, -0.08, 1.54);

  bowlGroup.add(bowl, rim, stick1, stick2);
  bowlGroup.position.set(3.8, -0.55, -2.3);
  bowlGroup.rotation.set(0.35, -0.4, 0.12);
  scene.add(bowlGroup);

  // Rising soft steam rings drifting upward above the bowl
  const steamGeo = trackGeo(new THREE.TorusGeometry(0.75, 0.12, 12, 32));
  const steams = [0, 1, 2, 3].map((i) => {
    const m = new THREE.Mesh(steamGeo, steamMat);
    m.rotation.x = Math.PI / 2 + 0.15;
    m.position.set(3.8 + (i % 2 === 0 ? -0.15 : 0.18), 0.7 + i * 0.65, -2.3);
    scene.add(m);
    return { m, phase: i * 0.25 };
  });

  // Floating culinary herb leaves & spice droplets kept strictly in outer margins (clear of left headline text)
  const leafGeo = trackGeo(new THREE.SphereGeometry(0.32, 14, 10));
  leafGeo.scale(1.32, 0.16, 0.58);
  const leafSpecs = [
    { x: 5.5, y: 1.5, z: -2.4, s: 0.58, p: 0.0, mat: herbMat },
    { x: -6.1, y: -1.4, z: -2.8, s: 0.52, p: 1.5, mat: herbMat },
    { x: 4.8, y: 2.35, z: -3.0, s: 0.54, p: 2.4, mat: herbMat },
    { x: 2.4, y: 2.55, z: -3.4, s: 0.46, p: 3.3, mat: citrusMat },
    { x: 5.4, y: -2.1, z: -2.7, s: 0.5, p: 4.6, mat: citrusMat },
    { x: -6.3, y: -2.45, z: -3.1, s: 0.44, p: 5.4, mat: herbMat },
  ];
  const leaves = leafSpecs.map((cfg) => {
    const m = new THREE.Mesh(leafGeo, cfg.mat);
    m.position.set(cfg.x, cfg.y, cfg.z);
    m.rotation.set(cfg.p, cfg.p * 0.6, cfg.p * 0.4);
    scene.add(m);
    return { m, cfg };
  });

  return {
    applyTheme(theme) {
      const dark = theme === "dark";
      ambient.color.setHex(dark ? 0x1a3652 : 0xf0f9ff);
      warmKey.intensity = dark ? 1.25 : 1.55;
      bowlMat.color.setHex(dark ? 0x1c3a57 : 0xffffff);
      bowlMat.opacity = dark ? 0.58 : 0.78;
      bowlRimMat.color.setHex(dark ? 0x62c6f5 : 0x0ea5e9);
      herbMat.color.setHex(dark ? 0x4ade80 : 0x22c55e);
      herbMat.opacity = dark ? 0.36 : 0.42;
      citrusMat.opacity = dark ? 0.34 : 0.38;
      steamMat.color.setHex(dark ? 0x62c6f5 : 0xcceeff);
      steamMat.opacity = dark ? 0.16 : 0.24;
    },
    update(t, px, py, scroll) {
      camera.position.x = Math.cos(t * 0.14) * 0.28 + px * 0.28;
      camera.position.y = 0.25 - scroll * 0.7 - py * 0.18;
      camera.lookAt(0, -scroll * 0.35, -2.2);

      bowlGroup.rotation.y = -0.4 + Math.sin(t * 0.38) * 0.22 + px * 0.18;
      bowlGroup.position.y = -0.55 + Math.sin(t * 0.7) * 0.14;

      for (const s of steams) {
        const cycle = (t * 0.22 + s.phase) % 1;
        s.m.position.y = 0.7 + cycle * 2.5;
        s.m.position.x = 3.8 + Math.sin(t * 0.9 + s.phase * 6) * 0.22;
        const scale = 0.55 + cycle * 1.15;
        s.m.scale.set(scale, scale, 0.7);
      }

      for (const { m, cfg } of leaves) {
        m.position.y = cfg.y + Math.sin(t * cfg.s + cfg.p) * 0.26;
        m.rotation.x = cfg.p + Math.sin(t * cfg.s * 0.7) * 0.35;
        m.rotation.y = cfg.p * 0.6 + t * 0.25;
      }
    },
  };
}

/* ============================================================================
   3. DINING TABLES — Elegant Restaurant Interior (Bistro Tables & Sunlight)
   ============================================================================ */
function buildTablesInteriorScene(THREE, scene, camera, { trackGeo, trackMat }) {
  const ambient = new THREE.AmbientLight(0xeef8ff, 1.35);
  const sunLight = new THREE.DirectionalLight(0xfffbe8, 1.7);
  sunLight.position.set(-6, 8, 6);
  const blueBounce = new THREE.DirectionalLight(0x62c6f5, 1.0);
  blueBounce.position.set(7, -2, 4);
  scene.add(ambient, sunLight, blueBounce);

  const glassTopMat = trackMat(new THREE.MeshPhysicalMaterial({
    color: 0xdff4ff, roughness: 0.1, metalness: 0.08, transmission: 0.55, transparent: true, opacity: 0.45,
  }));
  const frameMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0x1689d8, roughness: 0.22, metalness: 0.38, transparent: true, opacity: 0.68,
  }));
  const ivoryMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xffffff, roughness: 0.32, metalness: 0.06, transparent: true, opacity: 0.76,
  }));
  const rayMat = trackMat(new THREE.MeshBasicMaterial({
    color: 0x8ad9ff, transparent: true, opacity: 0.11, depthWrite: false, side: THREE.DoubleSide,
  }));

  function createBistroTable(scale) {
    const g = new THREE.Group();
    const top = new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(1.35, 1.35, 0.08, 40)), glassTopMat);
    const edge = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(1.35, 0.036, 12, 48)), frameMat);
    edge.rotation.x = Math.PI / 2;
    const stem = new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(0.08, 0.11, 1.65, 16)), frameMat);
    stem.position.y = -0.84;
    const base = new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(0.55, 0.68, 0.09, 28)), ivoryMat);
    base.position.y = -1.68;

    // Tiny centered porcelain centerpiece vase on top
    const vase = new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(0.12, 0.18, 0.36, 20)), ivoryMat);
    vase.position.y = 0.22;

    g.add(top, edge, stem, base, vase);
    g.scale.setScalar(scale);
    return g;
  }

  const t1 = createBistroTable(1.05);
  t1.position.set(4.1, -0.3, -2.0);
  t1.rotation.set(0.32, -0.45, 0.08);

  const t2 = createBistroTable(0.78);
  t2.position.set(-4.6, 0.75, -3.2);
  t2.rotation.set(0.28, 0.5, -0.06);

  const t3 = createBistroTable(0.65);
  t3.position.set(-3.9, -2.2, -2.6);
  t3.rotation.set(0.42, 0.22, 0.04);

  scene.add(t1, t2, t3);

  // Soft diagonal sunlit architectural planes
  const rayGeo = trackGeo(new THREE.PlaneGeometry(1.4, 9.5));
  const rays = [-3.2, 0.6, 4.2].map((x, idx) => {
    const r = new THREE.Mesh(rayGeo, rayMat);
    r.position.set(x, 0.5, -4.6 - idx * 0.4);
    r.rotation.z = -0.42;
    scene.add(r);
    return { r, baseX: x, idx };
  });

  return {
    applyTheme(theme) {
      const dark = theme === "dark";
      ambient.color.setHex(dark ? 0x16324d : 0xeef8ff);
      glassTopMat.color.setHex(dark ? 0x38bdf8 : 0xdff4ff);
      glassTopMat.opacity = dark ? 0.3 : 0.46;
      frameMat.color.setHex(dark ? 0x62c6f5 : 0x1689d8);
      ivoryMat.color.setHex(dark ? 0x1f3d5c : 0xffffff);
      rayMat.color.setHex(dark ? 0x38bdf8 : 0x8ad9ff);
      rayMat.opacity = dark ? 0.07 : 0.11;
    },
    update(t, px, py, scroll) {
      camera.position.x = Math.sin(t * 0.15) * 0.42 + px * 0.35;
      camera.position.y = 0.4 - scroll * 0.85 - py * 0.2;
      camera.lookAt(0, -scroll * 0.35, -2.4);

      t1.position.y = -0.3 + Math.sin(t * 0.62) * 0.16;
      t1.rotation.y = -0.45 + Math.sin(t * 0.32) * 0.18;
      t2.position.y = 0.75 + Math.cos(t * 0.55) * 0.15;
      t2.rotation.y = 0.5 + Math.cos(t * 0.28) * 0.16;
      t3.position.y = -2.2 + Math.sin(t * 0.5 + 1.8) * 0.14;

      for (const item of rays) {
        item.r.position.x = item.baseX + Math.sin(t * 0.25 + item.idx) * 0.35;
      }
    },
  };
}

/* ============================================================================
   4. ABOUT — Restaurant Craftsmanship (Chef Cloche Dome & Warm Studio Rings)
   ============================================================================ */
function buildAboutCraftsmanshipScene(THREE, scene, camera, { trackGeo, trackMat }) {
  const ambient = new THREE.AmbientLight(0xf6f9fc, 1.25);
  const amberKey = new THREE.DirectionalLight(0xffdfb0, 1.65);
  amberKey.position.set(6, 6, 7);
  const skyRim = new THREE.DirectionalLight(0x62c6f5, 1.3);
  skyRim.position.set(-6, -2, 5);
  scene.add(ambient, amberKey, skyRim);

  const clocheMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xe6f2fa, roughness: 0.18, metalness: 0.74, transparent: true, opacity: 0.76,
  }));
  const warmAccentMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xd99b4e, roughness: 0.24, metalness: 0.68, transparent: true, opacity: 0.72,
  }));
  const orbitRingMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0x1689d8, roughness: 0.22, metalness: 0.3, transparent: true, opacity: 0.44,
  }));

  // Chef Serving Cloche Dome + Tray on right side
  const clocheGroup = new THREE.Group();
  const dome = new THREE.Mesh(
    trackGeo(new THREE.SphereGeometry(1.72, 40, 24, 0, Math.PI * 2, 0, Math.PI * 0.5)),
    clocheMat
  );
  const handleRing = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(0.22, 0.055, 12, 28)), warmAccentMat);
  handleRing.position.y = 1.84;
  const tray = new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(2.15, 1.88, 0.1, 48)), clocheMat);
  tray.position.y = -0.05;
  const trayTrim = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(2.12, 0.048, 12, 56)), warmAccentMat);
  trayTrim.rotation.x = Math.PI / 2;
  trayTrim.position.y = 0.0;

  clocheGroup.add(dome, handleRing, tray, trayTrim);
  clocheGroup.position.set(4.1, 0.1, -2.2);
  clocheGroup.rotation.set(0.32, -0.35, -0.1);
  scene.add(clocheGroup);

  // Subtle architectural precision rings representing culinary craft
  const ring1 = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(2.9, 0.032, 12, 72)), orbitRingMat);
  ring1.position.set(4.1, 0.1, -2.5);
  ring1.rotation.set(1.1, 0.4, 0);

  const ring2 = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(1.65, 0.03, 12, 56)), warmAccentMat);
  ring2.position.set(-4.7, -0.8, -2.8);
  ring2.rotation.set(0.7, -0.5, 0.3);

  const pearls = [
    { x: -4.8, y: 1.7, z: -2.5, r: 0.34, s: 0.55, p: 0.4 },
    { x: -3.4, y: -1.9, z: -2.4, r: 0.24, s: 0.72, p: 2.1 },
    { x: 5.2, y: 2.2, z: -2.9, r: 0.28, s: 0.6, p: 3.8 },
  ].map((cfg) => {
    const m = new THREE.Mesh(trackGeo(new THREE.SphereGeometry(cfg.r, 20, 20)), warmAccentMat);
    m.position.set(cfg.x, cfg.y, cfg.z);
    scene.add(m);
    return { m, cfg };
  });

  scene.add(ring1, ring2);

  return {
    applyTheme(theme) {
      const dark = theme === "dark";
      ambient.color.setHex(dark ? 0x1b334c : 0xf6f9fc);
      amberKey.intensity = dark ? 1.3 : 1.65;
      clocheMat.color.setHex(dark ? 0x264869 : 0xe6f2fa);
      clocheMat.opacity = dark ? 0.58 : 0.76;
      warmAccentMat.color.setHex(dark ? 0xfbbf24 : 0xd99b4e);
      warmAccentMat.opacity = dark ? 0.54 : 0.7;
      orbitRingMat.color.setHex(dark ? 0x62c6f5 : 0x1689d8);
    },
    update(t, px, py, scroll) {
      camera.position.x = Math.sin(t * 0.12) * 0.3 + px * 0.28;
      camera.position.y = 0.25 - scroll * 0.75 - py * 0.18;
      camera.lookAt(0, -scroll * 0.3, -2.2);

      clocheGroup.position.y = 0.1 + Math.sin(t * 0.68) * 0.16;
      clocheGroup.rotation.y = -0.35 + t * 0.14 + px * 0.2;
      ring1.rotation.z = t * 0.18;
      ring1.rotation.x = 1.1 + Math.sin(t * 0.3) * 0.14;
      ring2.rotation.y = -0.5 - t * 0.2;

      for (const { m, cfg } of pearls) {
        m.position.y = cfg.y + Math.sin(t * cfg.s + cfg.p) * 0.22;
      }
    },
  };
}

/* ============================================================================
   5. CART — Minimal Premium Motion (Calm Coasters & Uncluttered Checkout)
   ============================================================================ */
function buildCartMinimalScene(THREE, scene, camera, { trackGeo, trackMat }) {
  const ambient = new THREE.AmbientLight(0xf0f9ff, 1.3);
  const softKey = new THREE.DirectionalLight(0xffffff, 1.4);
  softKey.position.set(4, 6, 7);
  const cyanRim = new THREE.DirectionalLight(0x62c6f5, 0.95);
  cyanRim.position.set(-5, -3, 5);
  scene.add(ambient, softKey, cyanRim);

  const coasterMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0xffffff, roughness: 0.22, metalness: 0.06, transparent: true, opacity: 0.68,
  }));
  const skyRingMat = trackMat(new THREE.MeshStandardMaterial({
    color: 0x1689d8, roughness: 0.2, metalness: 0.24, transparent: true, opacity: 0.56,
  }));
  const glassMat = trackMat(new THREE.MeshPhysicalMaterial({
    color: 0x62c6f5, roughness: 0.16, metalness: 0.04, transmission: 0.5, transparent: true, opacity: 0.28,
  }));

  // Twin minimal porcelain coasters anchored strictly in outer corners to keep checkout 100% dominant
  const makeCoaster = (r) => {
    const g = new THREE.Group();
    g.add(new THREE.Mesh(trackGeo(new THREE.CylinderGeometry(r, r * 0.88, 0.09, 36)), coasterMat));
    const trim = new THREE.Mesh(trackGeo(new THREE.TorusGeometry(r * 0.96, 0.032, 12, 48)), skyRingMat);
    trim.rotation.x = Math.PI / 2;
    trim.position.y = 0.04;
    g.add(trim);
    return g;
  };

  const cTopRight = makeCoaster(1.35);
  cTopRight.position.set(4.8, 1.9, -2.6);
  cTopRight.rotation.set(0.65, -0.3, 0.15);

  const cBottomLeft = makeCoaster(1.1);
  cBottomLeft.position.set(-5.0, -1.75, -2.8);
  cBottomLeft.rotation.set(0.7, 0.35, -0.18);

  // Subtle small cutlery icon accent near top-right coaster
  const cutlery = new THREE.Group();
  const blade = new THREE.Mesh(trackGeo(new THREE.CapsuleGeometry(0.038, 1.15, 6, 10)), skyRingMat);
  blade.rotation.z = 0.52;
  const spoonStick = new THREE.Mesh(trackGeo(new THREE.CapsuleGeometry(0.038, 1.15, 6, 10)), skyRingMat);
  spoonStick.rotation.z = -0.52;
  cutlery.add(blade, spoonStick);
  cutlery.position.set(4.95, -1.85, -2.4);

  scene.add(cTopRight, cBottomLeft, cutlery);

  const droplets = [
    { x: -4.8, y: 1.85, z: -3.0, r: 0.42, s: 0.42, p: 0.5 },
    { x: 5.3, y: 0.15, z: -3.2, r: 0.32, s: 0.48, p: 2.3 },
    { x: -2.9, y: -2.35, z: -3.1, r: 0.28, s: 0.38, p: 4.1 },
  ].map((cfg) => {
    const m = new THREE.Mesh(trackGeo(new THREE.SphereGeometry(cfg.r, 20, 20)), glassMat);
    m.position.set(cfg.x, cfg.y, cfg.z);
    scene.add(m);
    return { m, cfg };
  });

  return {
    applyTheme(theme) {
      const dark = theme === "dark";
      ambient.color.setHex(dark ? 0x162f48 : 0xf0f9ff);
      coasterMat.color.setHex(dark ? 0x1c3854 : 0xffffff);
      coasterMat.opacity = dark ? 0.5 : 0.68;
      skyRingMat.color.setHex(dark ? 0x62c6f5 : 0x1689d8);
      glassMat.color.setHex(dark ? 0x38bdf8 : 0x62c6f5);
      glassMat.opacity = dark ? 0.22 : 0.28;
    },
    update(t, px, py) {
      camera.position.x = px * 0.18;
      camera.position.y = 0.25 - py * 0.12;
      camera.lookAt(0, 0, -2.6);

      cTopRight.position.y = 1.9 + Math.sin(t * 0.48) * 0.12;
      cTopRight.rotation.y = -0.3 + Math.sin(t * 0.24) * 0.15;
      cBottomLeft.position.y = -1.75 + Math.cos(t * 0.44) * 0.12;
      cutlery.rotation.y = Math.sin(t * 0.35) * 0.22;

      for (const { m, cfg } of droplets) {
        m.position.y = cfg.y + Math.sin(t * cfg.s + cfg.p) * 0.16;
      }
    },
  };
}
