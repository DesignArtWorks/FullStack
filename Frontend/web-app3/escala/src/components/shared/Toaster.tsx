"use client";

import { Toaster } from "react-hot-toast";
import { Toaster as SonnerToaster } from "@/components/ui/sonner";

// As telas usam as duas bibliotecas de aviso; sem os dois componentes montados,
// os avisos de uma delas nunca aparecem.
export const AppToaster = () => {
  return (
    <>
      <Toaster position="top-right" />
      <SonnerToaster position="top-right" richColors closeButton />
    </>
  );
};
