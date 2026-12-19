"use strict";
const CACHE="nivara-web-v2";
const SHELL=["./","./index.html","./styles.css","./app.js","./manifest.webmanifest","./icon.svg"];
const DATA=["./data/health_knowledge.csv","./data/cycle_insights.csv","./data/pregnancy_knowledge.csv","./data/symptom_intelligence.csv","./data/wellness_messages.csv","./data/offline_chatbot.csv"];
self.addEventListener("install",event=>event.waitUntil(caches.open(CACHE).then(c=>c.addAll([...SHELL,...DATA])).then(()=>self.skipWaiting())));
self.addEventListener("activate",event=>event.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener("fetch",event=>{const req=event.request;if(req.method!=="GET"||new URL(req.url).origin!==location.origin)return;const url=new URL(req.url);if(url.pathname.includes("/app/data/")){event.respondWith(caches.open(CACHE).then(async cache=>{try{const fresh=await fetch(req);if(fresh.ok)cache.put(req,fresh.clone());return fresh}catch(_){return (await cache.match(req))||Response.error()}}));return}event.respondWith(caches.match(req).then(cached=>cached||fetch(req).then(res=>{if(res.ok){const copy=res.clone();caches.open(CACHE).then(c=>c.put(req,copy))}return res})))});
