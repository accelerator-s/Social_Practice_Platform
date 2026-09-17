const DATABASE = "project-declarations";
const STORE = "declarations";

function database() {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DATABASE, 1);
    request.onupgradeneeded = () => request.result.createObjectStore(STORE);
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

async function transaction(key, mode, value, remove = false) {
  const db = await database();
  try {
    return await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, mode);
      const store = tx.objectStore(STORE);
      const request = mode === "readonly" ? store.get(key) : remove ? store.delete(key) : store.put(value, key);
      tx.oncomplete = () => resolve(request.result);
      tx.onerror = () => reject(tx.error);
      tx.onabort = () => reject(tx.error || new Error("Local storage transaction aborted"));
    });
  } finally { db.close(); }
}

export const readDeclaration = (key) => transaction(key, "readonly");
export const writeDeclaration = (key, value) => transaction(key, "readwrite", value);
export const removeDeclaration = (key) => transaction(key, "readwrite", undefined, true);

export function declarationAttachments(content = "", localImages = []) {
  const images = [];
  let text = content;
  for (const image of localImages) {
    if (!text.includes(image.url)) continue;
    text = text.split(image.url).join(`/__declaration_image_${images.length}__`);
    images.push(image.file);
  }
  return { content: text, images };
}
